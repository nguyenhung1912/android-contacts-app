package com.contactsapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.contactsapp.ui.theme.ContactsAppTheme
import com.contactsapp.util.PermissionUtils
import com.contactsapp.view.screens.MainAppScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            ContactsAppTheme {
                MainAppScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val app = application as? ContactsApplication ?: return
        if (PermissionUtils.hasContactsPermissions(this)) {
            app.syncRepository.startObservingSystemContacts()
            lifecycleScope.launch(Dispatchers.IO) {
                app.syncRepository.syncAll()
            }
        }
    }
}
