package com.contactsapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contactsapp.data.model.User
import com.contactsapp.data.network.ApiService
import com.contactsapp.data.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel quản lý dữ liệu người dùng từ Retrofit MockAPI.
 * Áp dụng kiến trúc Unidirectional Data Flow (UDF) với MutableLiveData và LiveData.
 */
class UserViewModel(
    private val apiService: ApiService = RetrofitClient.apiService
) : ViewModel() {

    // Danh sách người dùng
    private val _userList = MutableLiveData<List<User>>(emptyList())
    val userList: LiveData<List<User>> = _userList

    // Chi tiết một người dùng được chọn
    private val _userDetail = MutableLiveData<User?>(null)
    val userDetail: LiveData<User?> = _userDetail

    // Trạng thái đang tải dữ liệu danh sách/chi tiết
    private val _isLoading = MutableLiveData<Boolean>(false)
    val isLoading: LiveData<Boolean> = _isLoading

    // Trạng thái thao tác CRUD (thêm, sửa, xóa) đang xử lý
    private val _isActionInProgress = MutableLiveData<Boolean>(false)
    val isActionInProgress: LiveData<Boolean> = _isActionInProgress

    // Thông báo lỗi khi tải danh sách người dùng
    private val _errorUserList = MutableLiveData<String?>(null)
    val errorUserList: LiveData<String?> = _errorUserList

    // Thông báo lỗi khi tải chi tiết người dùng
    private val _errorUserDetail = MutableLiveData<String?>(null)
    val errorUserDetail: LiveData<String?> = _errorUserDetail

    // Thông báo sự kiện UI (Toast / Thông báo hoàn thành thao tác)
    private val _uiMessage = MutableLiveData<String?>(null)
    val uiMessage: LiveData<String?> = _uiMessage

    init {
        fetchUserList()
    }

    /**
     * Lấy toàn bộ danh sách người dùng từ API bằng Coroutines trong viewModelScope.
     */
    fun fetchUserList() {
        _isLoading.value = true
        _errorUserList.value = null
        viewModelScope.launch {
            try {
                val result = apiService.getUsers()
                _userList.value = result
            } catch (e: Exception) {
                _errorUserList.value = e.localizedMessage ?: "Lỗi kết nối khi tải danh sách người dùng"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Lấy thông tin chi tiết một người dùng theo ID dạng String.
     */
    fun fetchUserDetail(id: String) {
        _isLoading.value = true
        _errorUserDetail.value = null
        viewModelScope.launch {
            try {
                val user = apiService.getUser(id)
                _userDetail.value = user
            } catch (e: Exception) {
                _errorUserDetail.value = e.localizedMessage ?: "Lỗi kết nối khi tải chi tiết người dùng"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Hỗ trợ lấy chi tiết người dùng theo ID dạng Int theo đúng đặc tả ban đầu.
     */
    fun fetchUserDetail(id: Int) {
        fetchUserDetail(id.toString())
    }

    /**
     * Thêm một người dùng mới thông qua POST request.
     */
    fun createUser(user: User, onSuccess: (() -> Unit)? = null) {
        _isActionInProgress.value = true
        viewModelScope.launch {
            try {
                apiService.createUser(user)
                _uiMessage.value = "Thêm người dùng \"${user.name}\" thành công!"
                fetchUserList()
                onSuccess?.invoke()
            } catch (e: Exception) {
                _uiMessage.value = "Thêm người dùng thất bại: ${e.localizedMessage ?: "Lỗi mạng"}"
            } finally {
                _isActionInProgress.value = false
            }
        }
    }

    /**
     * Cập nhật thông tin người dùng qua PUT request.
     */
    fun updateUser(id: String, user: User, onSuccess: (() -> Unit)? = null) {
        _isActionInProgress.value = true
        viewModelScope.launch {
            try {
                val updatedUser = apiService.updateUser(id, user)
                _userDetail.value = updatedUser
                _uiMessage.value = "Cập nhật thông tin \"${user.name}\" thành công!"
                fetchUserList()
                onSuccess?.invoke()
            } catch (e: Exception) {
                _uiMessage.value = "Cập nhật thất bại: ${e.localizedMessage ?: "Lỗi mạng"}"
            } finally {
                _isActionInProgress.value = false
            }
        }
    }

    /**
     * Xóa người dùng khỏi API qua DELETE request.
     */
    fun deleteUser(id: String, onSuccess: (() -> Unit)? = null) {
        _isActionInProgress.value = true
        viewModelScope.launch {
            try {
                apiService.deleteUser(id)
                _uiMessage.value = "Đã xóa người dùng thành công!"
                fetchUserList()
                onSuccess?.invoke()
            } catch (e: Exception) {
                _uiMessage.value = "Xóa người dùng thất bại: ${e.localizedMessage ?: "Lỗi mạng"}"
            } finally {
                _isActionInProgress.value = false
            }
        }
    }

    /**
     * Xóa thông báo UI sau khi đã hiển thị xong.
     */
    fun clearUiMessage() {
        _uiMessage.value = null
    }

    /**
     * Xóa cache chi tiết người dùng khi thoát màn hình chi tiết.
     */
    fun clearUserDetail() {
        _userDetail.value = null
        _errorUserDetail.value = null
    }

    /**
     * Xóa các lỗi đã phát sinh.
     */
    fun clearErrors() {
        _errorUserList.value = null
        _errorUserDetail.value = null
    }
}
