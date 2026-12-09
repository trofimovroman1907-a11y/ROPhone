package com.rophone.dialer.ui

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.rophone.dialer.data.PhoneRepository

class MainActivity : ComponentActivity() {
    private lateinit var repository: PhoneRepository
    private val refreshCounter = mutableIntStateOf(0)
    private val initialDialNumber = mutableStateOf("")

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshCounter.intValue++
    }

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshCounter.intValue++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = PhoneRepository(this)
        enableEdgeToEdge()
        initialDialNumber.value = intent?.data?.schemeSpecificPart.orEmpty()
        setContent {
            ROPhoneRoot(
                repository = repository,
                refreshKey = refreshCounter.intValue,
                initialDialNumber = initialDialNumber.value,
                isDefaultDialer = isDefaultDialer(),
                isCallScreeningApp = isCallScreeningApp(),
                onRequestPermissions = ::requestAppPermissions,
                onRequestDialerRole = ::requestDialerRole,
                onRequestScreeningRole = ::requestScreeningRole
            )
        }
    }

    override fun onResume() {
        super.onResume()
        if (::repository.isInitialized) refreshCounter.intValue++
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        initialDialNumber.value = intent.data?.schemeSpecificPart.orEmpty()
        refreshCounter.intValue++
    }

    private fun isDefaultDialer(): Boolean {
        val manager = getSystemService(RoleManager::class.java) ?: return false
        return manager.isRoleHeld(RoleManager.ROLE_DIALER)
    }

    private fun isCallScreeningApp(): Boolean {
        val manager = getSystemService(RoleManager::class.java) ?: return false
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && manager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }

    private fun requestDialerRole() {
        val manager = getSystemService(RoleManager::class.java) ?: return
        if (manager.isRoleAvailable(RoleManager.ROLE_DIALER) && !manager.isRoleHeld(RoleManager.ROLE_DIALER)) {
            roleLauncher.launch(manager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
        }
    }

    private fun requestScreeningRole() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val manager = getSystemService(RoleManager::class.java) ?: return
        if (manager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) && !manager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
            roleLauncher.launch(manager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
        }
    }

    private fun requestAppPermissions() {
        val requested = mutableListOf(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.CALL_PHONE
        ).filter { !repository.hasPermission(it) }
        if (requested.isNotEmpty()) permissionsLauncher.launch(requested.toTypedArray())
        else refreshCounter.intValue++
    }
}
