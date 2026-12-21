package com.privacysnitch.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val AD_ID_PERMISSION = "com.google.android.gms.permission.AD_ID"
private const val GOOGLE_AD_SETTINGS = "com.google.android.gms.settings.ADS_PRIVACY"

/** Reads the package only after the section is opened, because large apps take a moment. */
@Composable
internal fun rememberEmbeddedSdks(app: AnalyzableApp?, requested: Boolean): Result<EmbeddedSdks>? {
    val manager = LocalContext.current.packageManager
    var wanted by remember(app?.packageName) { mutableStateOf(requested) }
    if (requested) wanted = true
    val result by produceState<Result<EmbeddedSdks>?>(null, app?.packageName, app?.iconRevision, wanted) {
        value = null
        if (app != null && wanted) value = try {
            Result.success(withContext(Dispatchers.IO) { manager.readEmbeddedSdks(app.packageName) })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure)
        }
    }
    return result
}

@Composable
internal fun ServerSharingHeader(result: Result<EmbeddedSdks>?, expanded: Boolean, onClick: () -> Unit) {
    val sdks = result?.getOrNull()
    val summary = when {
        result == null && !expanded -> stringResource(R.string.sdk_summary_unread)
        result == null -> stringResource(R.string.permission_loading)
        sdks == null -> stringResource(R.string.sdk_failed)
        sdks.sdks.isEmpty() -> stringResource(R.string.sdk_none)
        else -> stringResource(R.string.sdk_count, sdks.sdks.size)
    }
    Column(Modifier.padding(horizontal = 20.dp)) {
        ExpandableRow(expanded, onClick) {
            Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                Text(
                    stringResource(R.string.sdk_title),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                SharingNote(summary)
            }
        }
        HorizontalDivider()
    }
}

@Composable
internal fun ServerSharingContent(report: AppPermissionReport, result: Result<EmbeddedSdks>?) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val content = result?.getOrNull()
        if (content != null) {
            for (sdk in content.sdks) SdkRow(sdk, content.settings.filter { it.sdk == sdk })
            if (content.settings.isNotEmpty()) SharingNote(stringResource(R.string.sdk_settings_limits))
            SharingNote(stringResource(if (content.complete) R.string.sdk_limits else R.string.sdk_incomplete))
        }
        if (report.permissions.any { it.name == AD_ID_PERMISSION && it.granted == true }) {
            Text(stringResource(R.string.sharing_ad_id_allowed), style = MaterialTheme.typography.bodyMedium)
        }
        Text(stringResource(R.string.sharing_blind_spot), style = MaterialTheme.typography.bodyMedium)
        SharingNote(stringResource(R.string.sharing_request_hint))
        RequestButtons(report.app.label)
    }
}

@Composable
private fun SdkRow(sdk: KnownSdk, settings: List<SdkSetting>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(sdk.label, style = MaterialTheme.typography.bodyLarge)
        SharingNote(stringResource(R.string.sdk_operator, sdk.operator, stringResource(sdk.kind.title)))
        for (setting in settings) {
            SharingNote(
                stringResource(
                    if (setting.enabled) R.string.sdk_setting_on else R.string.sdk_setting_off,
                    stringResource(setting.title)
                )
            )
        }
        if (sdk.forwarding != null) {
            Text(stringResource(R.string.sdk_forwarding), style = MaterialTheme.typography.bodyMedium)
            WebLink(stringResource(R.string.sdk_forwarding_source), sdk.forwarding)
        }
    }
}

/** What the phone cannot see, and where the user can look or act instead. */
@Composable
internal fun ServerSharing(modifier: Modifier, onBack: () -> Unit) {
    Surface(modifier.fillMaxSize(), color = Color.White) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ScreenBackButton(onBack)
                Text(
                    stringResource(R.string.sharing_title),
                    modifier = Modifier.padding(end = 20.dp).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                GuideSection(R.string.sharing_how_title, R.string.sharing_how_text)
                GuideSection(R.string.sharing_match_title, R.string.sharing_match_text) {
                    WebLink(
                        stringResource(R.string.sharing_match_source),
                        "https://developers.facebook.com/docs/marketing-api/conversions-api/parameters/customer-information-parameters"
                    )
                }
                GuideSection(R.string.sharing_meta_title, R.string.sharing_meta_text) {
                    WebLink(stringResource(R.string.sharing_meta_open), "https://accountscenter.facebook.com/")
                }
                GuideSection(R.string.sharing_tiktok_title, R.string.sharing_tiktok_text)
                GuideSection(R.string.sharing_ad_id_title, R.string.sharing_ad_id_text) {
                    SettingsLink(R.string.sharing_ad_id_open, GOOGLE_AD_SETTINGS)
                    SettingsLink(R.string.observed_open, Settings.ACTION_PRIVACY_SETTINGS)
                }
                GuideSection(R.string.sharing_less_title, R.string.sharing_less_text)
                GuideSection(R.string.sharing_request_title, R.string.sharing_request_text) {
                    RequestButtons(null)
                    WebLink(
                        stringResource(R.string.sharing_request_source),
                        "https://curia.europa.eu/jcms/jcms/p1_3869655/fr"
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideSection(@StringRes title: Int, @StringRes text: Int, actions: @Composable () -> Unit = {}) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(title), Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium
        )
        Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
        actions()
    }
}

@Composable
private fun RequestButtons(appLabel: String?) {
    val context = LocalContext.current
    val name = appLabel ?: stringResource(R.string.request_app_placeholder)
    var failed by remember { mutableStateOf(false) }
    Column {
        for (request in PrivacyRequest.entries) {
            val subject = stringResource(request.subject, name)
            val body = stringResource(request.body, name)
            TextButton(onClick = { failed = !context.shareText(subject, body) }, contentPadding = PaddingValues(0.dp)) {
                Text(stringResource(request.button))
            }
        }
        if (failed) SharingNote(stringResource(R.string.request_failed))
    }
}

internal enum class PrivacyRequest(
    @get:StringRes val button: Int,
    @get:StringRes val subject: Int,
    @get:StringRes val body: Int
) {
    ACCESS(R.string.request_access_button, R.string.request_access_subject, R.string.request_access_body),
    OBJECTION(R.string.request_objection_button, R.string.request_objection_subject, R.string.request_objection_body)
}

/** Opens Android's share sheet. The user chooses the app and the recipient and sends the text. */
private fun Context.shareText(subject: String, body: String): Boolean = try {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, subject)
        .putExtra(Intent.EXTRA_TEXT, body)
    startActivity(Intent.createChooser(send, null))
    true
} catch (_: ActivityNotFoundException) {
    false
}

@Composable
private fun WebLink(label: String, url: String) {
    val uriHandler = LocalUriHandler.current
    var failed by remember(url) { mutableStateOf(false) }
    TextButton(
        onClick = {
            failed = try {
                uriHandler.openUri(url)
                false
            } catch (_: IllegalArgumentException) {
                true
            }
        },
        contentPadding = PaddingValues(0.dp)
    ) { Text(label) }
    if (failed) SharingNote(stringResource(R.string.publisher_source_error))
}

@Composable
private fun SharingNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
