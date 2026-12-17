package ir.ghaam.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import ir.ghaam.app.data.GhaamDatabase
import ir.ghaam.app.license.GhaamLicenseActivationResult
import ir.ghaam.app.license.GhaamLicenseManager
import ir.ghaam.app.license.GhaamLicenseStatus
import kotlinx.coroutines.delay

@Composable
fun GhaamLicenseGate(database: GhaamDatabase) {
    val context = LocalContext.current
    var status by remember(context) { mutableStateOf(GhaamLicenseManager.status(context)) }
    var licenseCode by rememberSaveable { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var messageIsError by remember { mutableStateOf(true) }

    LaunchedEffect(context) {
        while (true) {
            delay(30_000L)
            status = GhaamLicenseManager.status(context)
        }
    }

    if (status.isActive) {
        GhaamRoot(database = database)
    } else {
        GhaamTheme(palette = GhaamPalettes.find("forest"), dark = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                LicenseActivationScreen(
                    status = status,
                    code = licenseCode,
                    message = message,
                    messageIsError = messageIsError,
                    onCodeChange = { licenseCode = it; message = null },
                    onActivate = {
                        when (GhaamLicenseManager.activate(context, licenseCode)) {
                            is GhaamLicenseActivationResult.Activated -> {
                                status = GhaamLicenseManager.status(context)
                                licenseCode = ""
                                messageIsError = false
                                message = "اشتراک گام با موفقیت برای ۹۰ روز فعال شد."
                            }
                            GhaamLicenseActivationResult.InvalidCode -> {
                                messageIsError = true
                                message = "کد واردشده معتبر نیست. کد را بررسی و دوباره وارد کنید."
                            }
                            GhaamLicenseActivationResult.AlreadyUsedOnThisInstall -> {
                                messageIsError = true
                                message = "این کد قبلاً در این نصب استفاده شده است."
                            }
                            GhaamLicenseActivationResult.SubscriptionStillActive -> {
                                messageIsError = true
                                message = "اشتراک فعلی هنوز فعال است؛ پس از پایان آن می‌توانید کد بعدی را وارد کنید."
                            }
                            GhaamLicenseActivationResult.CouldNotSave -> {
                                messageIsError = true
                                message = "ذخیره‌سازی فعال‌سازی انجام نشد. دوباره تلاش کنید."
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun LicenseActivationScreen(
    status: GhaamLicenseStatus,
    code: String,
    message: String?,
    messageIsError: Boolean,
    onCodeChange: (String) -> Unit,
    onActivate: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "گام",
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "گزارش امروز من",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(28.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = if (status.hasExpiredBefore) "اشتراک شما به پایان رسیده است" else "فعال‌سازی گام",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "برای استفاده از برنامه، کد اشتراکی را که پس از خرید دریافت کرده‌اید وارد کنید. فعال‌سازی بدون اینترنت انجام می‌شود.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 23.sp
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    OutlinedTextField(
                        value = code,
                        onValueChange = onCodeChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("کد فعال‌سازی") },
                        placeholder = { Text("کد را اینجا جای‌گذاری کنید") },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            keyboardType = KeyboardType.Ascii
                        )
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onActivate,
                        enabled = code.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("فعال‌سازی اشتراک", fontWeight = FontWeight.Bold)
                    }
                    if (message != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = message,
                            color = if (messageIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp,
                            lineHeight = 21.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "هر کد از اولین فعال‌سازی، ۹۰ روز اعتبار دارد. برای تمدید، پس از پایان دوره کد بعدی را وارد کنید.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
