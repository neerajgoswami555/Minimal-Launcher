package com.soft.minimallauncher

import android.app.role.RoleManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private val roleManager by lazy { getSystemService(RoleManager::class.java) }

    // onResume re-checks the role after the system dialog closes.
    private val requestHomeRole =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsState()
            MinimalTheme {
                LauncherScreen(
                    state = state,
                    onOpenDrawer = viewModel::openDrawer,
                    onCloseDrawer = viewModel::closeDrawer,
                    onSearch = viewModel::search,
                    onOpenApp = { if (!viewModel.open(it)) toast(getString(R.string.cannot_open)) },
                    onAppInfo = { if (!viewModel.openAppInfo(it)) toast(getString(R.string.cannot_open)) },
                    onToggleHome = {
                        if (!viewModel.toggleHome(it)) {
                            toast(getString(R.string.home_full, LauncherViewModel.MAX_HOME_APPS))
                        }
                    },
                    onSetDefault = {
                        requestHomeRole.launch(
                            roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                        )
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.setDefault(
            !roleManager.isRoleAvailable(RoleManager.ROLE_HOME) ||
                roleManager.isRoleHeld(RoleManager.ROLE_HOME)
        )
    }

    override fun onStop() {
        super.onStop()
        // Come back to the home screen, not a half-finished search.
        if (!isChangingConfigurations) viewModel.closeDrawer()
    }

    /** The Home button was pressed while the launcher was already open. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.closeDrawer()
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
