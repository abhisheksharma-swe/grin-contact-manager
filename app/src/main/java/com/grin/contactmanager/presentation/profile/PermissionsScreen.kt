package com.grin.contactmanager.presentation.profile

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.grin.contactmanager.R
import com.grin.contactmanager.presentation.components.GrinButton
import com.grin.contactmanager.presentation.components.GrinCard
import com.grin.contactmanager.presentation.components.IconBubble
import com.grin.contactmanager.presentation.components.SoftButton
import com.grin.contactmanager.presentation.theme.Dimensions

@Composable
fun PermissionsScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimensions.ScreenPadding),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(60.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(stringResource(R.string.permissions_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
        }
        Text(
            stringResource(R.string.permissions_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RuntimePermissionCard(
                icon = Icons.Outlined.Contacts,
                title = R.string.permission_contacts,
                body = R.string.permission_contacts_body,
                permission = Manifest.permission.READ_CONTACTS,
            )
            RuntimePermissionCard(
                icon = Icons.Outlined.Notifications,
                title = R.string.permission_notifications,
                body = R.string.permission_notifications_body,
                // Before Android 13 there is no runtime prompt; only the system toggle exists.
                permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.POST_NOTIFICATIONS else null,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun RuntimePermissionCard(icon: ImageVector, title: Int, body: Int, permission: String?) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    fun isGranted() = if (permission == null) {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    } else {
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    var granted by remember { mutableStateOf(isGranted()) }
    // The user can change the grant in system settings and come back.
    LifecycleResumeEffect(Unit) {
        granted = isGranted()
        onPauseOrDispose { }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
        granted = result
        // Denied with no rationale to show means Android will not prompt again.
        if (!result && permission != null && activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)) {
            context.openAppSettings()
        }
    }

    GrinCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBubble(icon)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text(
                        stringResource(if (granted) R.string.permission_allowed else R.string.permission_not_allowed),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                }
            }
            Text(
                stringResource(body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            if (granted) {
                SoftButton(stringResource(R.string.permission_manage), onClick = { context.openAppSettings() }, modifier = Modifier.fillMaxWidth())
            } else {
                GrinButton(
                    stringResource(R.string.permission_allow),
                    onClick = { if (permission == null) context.openAppSettings() else launcher.launch(permission) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

internal fun Context.openAppSettings() {
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
}
