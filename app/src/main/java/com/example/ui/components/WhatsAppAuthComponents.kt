package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.auth.WhatsAppOtpPurpose
import com.example.model.Account
import com.example.model.WhatsAppAuthConfig
import com.example.ui.theme.Button
import com.example.ui.theme.OutlinedButton
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.viewmodel.WhatsAppOtpUiState
import kotlinx.coroutines.delay

@Composable
private fun rememberCooldownSeconds(cooldownUntilMillis: Long): Int {
    var secondsLeft by remember(cooldownUntilMillis) {
        mutableIntStateOf(
            ((cooldownUntilMillis - System.currentTimeMillis()).coerceAtLeast(0L) / 1000L).toInt()
        )
    }
    LaunchedEffect(cooldownUntilMillis) {
        while (true) {
            val remainingMs = cooldownUntilMillis - System.currentTimeMillis()
            if (remainingMs <= 0L) {
                secondsLeft = 0
                break
            }
            secondsLeft = ((remainingMs + 999L) / 1000L).toInt()
            delay(500L)
        }
    }
    return secondsLeft
}

@Composable
fun WhatsAppOtpLoginSection(
    role: String,
    phone: String,
    onPhoneChange: (String) -> Unit,
    otpCode: String,
    onOtpCodeChange: (String) -> Unit,
    config: WhatsAppAuthConfig,
    otpState: WhatsAppOtpUiState,
    statusSummary: String,
    isReady: Boolean,
    authBusy: Boolean,
    onSendOtp: () -> Unit,
    onVerifyAndLogin: () -> Unit,
    onChangeNumber: () -> Unit
) {
    val normalizedPhone = FormatUtils.normalizeIndianWhatsApp(phone)
    val isOtpSentForCurrent = otpState.purpose == WhatsAppOtpPurpose.LOGIN &&
        otpState.otpSent &&
        otpState.normalizedPhone == normalizedPhone &&
        normalizedPhone.isNotEmpty()
    val expectedLen = config.effectiveOtpLength()
    val cooldownSec = rememberCooldownSeconds(
        if (isOtpSentForCurrent) otpState.cooldownUntilMillis else 0L
    )
    val phoneError = phone.isNotBlank() && normalizedPhone.isEmpty()
    val roleTitle = when (role) {
        "VENDOR" -> "Vendor"
        "PARTNER" -> "Partner"
        else -> "Customer"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = if (isReady) ZomatoEmerald.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.dp,
                if (isReady) ZomatoEmerald.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isReady) Icons.Rounded.VerifiedUser else Icons.AutoMirrored.Rounded.Chat,
                    contentDescription = null,
                    tint = if (isReady) ZomatoEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WhatsApp OTP Authentication (Fast2SMS)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isReady) {
                            "Instant $expectedLen-digit verification code sent directly to your Indian WhatsApp."
                        } else {
                            statusSummary
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        OutlinedTextField(
            value = phone,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
                if (filtered.length <= 14) onPhoneChange(filtered)
            },
            label = { Text("Registered Indian WhatsApp Number (+91)") },
            prefix = { Text("+91 ") },
            enabled = !isOtpSentForCurrent && !otpState.sending && !otpState.verifying,
            isError = phoneError,
            supportingText = {
                Text(
                    if (phoneError) "Enter a valid 10-digit Indian WhatsApp number (starts with 6–9)"
                    else "We'll send a one-time verification code to this WhatsApp number"
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("whatsapp_login_phone_input")
        )

        if (!isOtpSentForCurrent) {
            Button(
                onClick = onSendOtp,
                enabled = !otpState.sending && !authBusy && normalizedPhone.isNotEmpty() && config.enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("whatsapp_send_otp_button")
            ) {
                if (otpState.sending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Sending WhatsApp OTP...")
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send WhatsApp OTP")
                }
            }
        } else {
            Surface(
                color = ZomatoEmerald.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ZomatoEmerald.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.MarkChatRead,
                        contentDescription = null,
                        tint = ZomatoEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = otpState.statusMessage
                            ?: "OTP sent on WhatsApp to ${otpState.maskedPhone}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            OutlinedTextField(
                value = otpCode,
                onValueChange = { raw ->
                    val digits = raw.filter(Char::isDigit).take(expectedLen)
                    onOtpCodeChange(digits)
                },
                label = { Text("Enter $expectedLen-Digit WhatsApp OTP") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("whatsapp_otp_code_input")
            )

            Button(
                onClick = onVerifyAndLogin,
                enabled = !otpState.verifying && !authBusy && otpCode.length == expectedLen,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("whatsapp_verify_login_button")
            ) {
                if (otpState.verifying || authBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Verifying OTP...")
                } else {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Verify OTP & Login as $roleTitle")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onChangeNumber,
                    enabled = !otpState.sending && !otpState.verifying,
                    modifier = Modifier.testTag("whatsapp_change_number_button")
                ) {
                    Text("Change Number")
                }
                TextButton(
                    onClick = onSendOtp,
                    enabled = cooldownSec == 0 && !otpState.sending && !otpState.verifying,
                    modifier = Modifier.testTag("whatsapp_resend_otp_button")
                ) {
                    Text(
                        if (cooldownSec > 0) "Resend in ${cooldownSec}s" else "Resend OTP"
                    )
                }
            }
        }

        if (otpState.purpose == WhatsAppOtpPurpose.LOGIN && !otpState.errorMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("whatsapp_login_error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = otpState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
fun WhatsAppRegistrationVerifyCard(
    rawPhone: String,
    config: WhatsAppAuthConfig,
    otpState: WhatsAppOtpUiState,
    isReady: Boolean,
    statusSummary: String,
    onSendOtp: () -> Unit,
    onVerifyOtp: (String) -> Unit
) {
    if (!config.enabled) return

    val normalized = FormatUtils.normalizeIndianWhatsApp(rawPhone)
    val isVerifiedForPhone = normalized.isNotEmpty() && otpState.verifiedPhone == normalized
    val isOtpSentForPhone = otpState.purpose == WhatsAppOtpPurpose.REGISTER &&
        otpState.otpSent &&
        otpState.normalizedPhone == normalized &&
        normalized.isNotEmpty()
    val expectedLen = config.effectiveOtpLength()
    var regOtpInput by remember(normalized, isOtpSentForPhone) { mutableStateOf("") }
    val cooldownSec = rememberCooldownSeconds(
        if (isOtpSentForPhone) otpState.cooldownUntilMillis else 0L
    )

    Surface(
        color = if (isVerifiedForPhone) ZomatoEmerald.copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (isVerifiedForPhone) ZomatoEmerald.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth().testTag("reg_whatsapp_verify_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isVerifiedForPhone) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "WhatsApp verified",
                        tint = ZomatoEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "WhatsApp Verified (+91 $normalized)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = ZomatoEmerald
                        )
                        Text(
                            text = "Verified via Fast2SMS WhatsApp OTP",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (config.requireOnRegistration && isReady) {
                                "WhatsApp Verification (Required *)"
                            } else {
                                "Verify WhatsApp via Fast2SMS OTP"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isReady) {
                                "Verify your WhatsApp number now for instant OTP login."
                            } else {
                                statusSummary
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!isOtpSentForPhone) {
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onSendOtp,
                            enabled = normalized.isNotEmpty() && !otpState.sending && isReady,
                            modifier = Modifier.testTag("reg_whatsapp_send_otp_button")
                        ) {
                            if (otpState.sending) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Send OTP", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                if (isOtpSentForPhone) {
                    Text(
                        text = otpState.statusMessage ?: "OTP sent on WhatsApp to ${otpState.maskedPhone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZomatoEmerald,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = regOtpInput,
                            onValueChange = { raw ->
                                regOtpInput = raw.filter(Char::isDigit).take(expectedLen)
                            },
                            label = { Text("$expectedLen-Digit OTP") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("reg_whatsapp_otp_input")
                        )
                        Button(
                            onClick = { onVerifyOtp(regOtpInput) },
                            enabled = regOtpInput.length == expectedLen && !otpState.verifying,
                            modifier = Modifier.height(52.dp).testTag("reg_whatsapp_verify_otp_button")
                        ) {
                            if (otpState.verifying) {
                                CircularProgressIndicator(
                                    Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text("Verify", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onSendOtp,
                            enabled = cooldownSec == 0 && !otpState.sending,
                            modifier = Modifier.testTag("reg_whatsapp_resend_otp_button")
                        ) {
                            Text(if (cooldownSec > 0) "Resend in ${cooldownSec}s" else "Resend OTP")
                        }
                    }
                }

                if (otpState.purpose == WhatsAppOtpPurpose.REGISTER && !otpState.errorMessage.isNullOrBlank()) {
                    Text(
                        text = otpState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun WhatsAppEnhancedForgotPasswordDialog(
    initialIdentifier: String,
    busy: Boolean,
    whatsAppAuthConfig: WhatsAppAuthConfig,
    isWhatsAppReady: Boolean,
    onVerifyByPin: (identifier: String, pinCode: String, onOk: (Account) -> Unit, onErr: (String) -> Unit) -> Unit,
    onSendResetWhatsAppOtp: (identifier: String, onSent: (Account, String, Int) -> Unit, onErr: (String) -> Unit) -> Unit,
    onVerifyResetWhatsAppOtp: (account: Account, otpCode: String, onOk: (Account) -> Unit, onErr: (String) -> Unit) -> Unit,
    onReset: (accountId: String, newPassword: String, confirmPassword: String, onOk: () -> Unit, onErr: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onPasswordResetComplete: (username: String) -> Unit
) {
    var verifyViaWhatsApp by remember { mutableStateOf(whatsAppAuthConfig.enabled && isWhatsAppReady) }
    var identifier by remember { mutableStateOf(initialIdentifier) }
    var pinCode by remember { mutableStateOf("") }
    var pendingOtpAccount by remember { mutableStateOf<Account?>(null) }
    var maskedResetPhone by remember { mutableStateOf("") }
    var resetOtpCode by remember { mutableStateOf("") }
    var cooldownUntilMs by remember { mutableLongStateOf(0L) }
    val cooldownSec = rememberCooldownSeconds(cooldownUntilMs)

    var verifiedAccount by remember { mutableStateOf<Account?>(null) }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showNewPass by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val expectedLen = whatsAppAuthConfig.effectiveOtpLength()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Rounded.LockReset,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(if (verifiedAccount == null) "Forgot Password" else "Set New Password")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val acc = verifiedAccount
                if (acc == null) {
                    if (whatsAppAuthConfig.enabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = verifyViaWhatsApp,
                                onClick = {
                                    verifyViaWhatsApp = true
                                    errorMessage = null
                                },
                                label = { Text("WhatsApp OTP") },
                                modifier = Modifier.testTag("forgot_mode_whatsapp")
                            )
                            FilterChip(
                                selected = !verifyViaWhatsApp,
                                onClick = {
                                    verifyViaWhatsApp = false
                                    pendingOtpAccount = null
                                    resetOtpCode = ""
                                    errorMessage = null
                                },
                                label = { Text("Registered PIN") },
                                modifier = Modifier.testTag("forgot_mode_pin")
                            )
                        }
                    }

                    if (verifyViaWhatsApp && whatsAppAuthConfig.enabled) {
                        Text(
                            "Enter your registered Username or Indian WhatsApp Number to receive a $expectedLen-digit verification OTP on WhatsApp.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = identifier,
                            onValueChange = {
                                identifier = it
                                pendingOtpAccount = null
                                resetOtpCode = ""
                                errorMessage = null
                            },
                            label = { Text("Username or Indian WhatsApp Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("forgot_identifier_input")
                        )
                        if (pendingOtpAccount != null) {
                            Surface(
                                color = ZomatoEmerald.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "OTP sent on WhatsApp to $maskedResetPhone",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = ZomatoEmerald,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            OutlinedTextField(
                                value = resetOtpCode,
                                onValueChange = { raw ->
                                    resetOtpCode = raw.filter(Char::isDigit).take(expectedLen)
                                    errorMessage = null
                                },
                                label = { Text("Enter $expectedLen-Digit WhatsApp OTP") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("forgot_whatsapp_otp_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        errorMessage = null
                                        onSendResetWhatsAppOtp(
                                            identifier,
                                            { matched, masked, cd ->
                                                pendingOtpAccount = matched
                                                maskedResetPhone = masked
                                                cooldownUntilMs = System.currentTimeMillis() + cd * 1000L
                                            },
                                            { err -> errorMessage = err }
                                        )
                                    },
                                    enabled = cooldownSec == 0 && !busy
                                ) {
                                    Text(if (cooldownSec > 0) "Resend in ${cooldownSec}s" else "Resend OTP")
                                }
                            }
                        }
                    } else {
                        Text(
                            "Enter your registered Username or Indian WhatsApp Number along with your registered 6-digit PIN code to verify your account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = identifier,
                            onValueChange = {
                                identifier = it
                                errorMessage = null
                            },
                            label = { Text("Username or Indian WhatsApp Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("forgot_identifier_input")
                        )
                        OutlinedTextField(
                            value = pinCode,
                            onValueChange = {
                                if (it.length <= 6 && it.all(Char::isDigit)) {
                                    pinCode = it
                                    errorMessage = null
                                }
                            },
                            label = { Text("Registered 6-Digit PIN Code") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("forgot_pin_input")
                        )
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                "Verified: ${acc.fullName} (@${acc.username})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${acc.role} • WhatsApp ${FormatUtils.formatIndianWhatsAppDisplay(acc.whatsappNumber ?: acc.phone)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            errorMessage = null
                        },
                        label = { Text("New Password (min 6 chars)") },
                        singleLine = true,
                        visualTransformation = if (showNewPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showNewPass = !showNewPass }) {
                                Icon(
                                    if (showNewPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle password"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("forgot_new_password_input")
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            errorMessage = null
                        },
                        label = { Text("Confirm New Password") },
                        singleLine = true,
                        visualTransformation = if (showNewPass) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("forgot_confirm_password_input")
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            val acc = verifiedAccount
            if (acc == null) {
                if (verifyViaWhatsApp && whatsAppAuthConfig.enabled) {
                    val targetAcc = pendingOtpAccount
                    if (targetAcc == null) {
                        Button(
                            onClick = {
                                errorMessage = null
                                onSendResetWhatsAppOtp(
                                    identifier,
                                    { matched, masked, cd ->
                                        pendingOtpAccount = matched
                                        maskedResetPhone = masked
                                        cooldownUntilMs = System.currentTimeMillis() + cd * 1000L
                                    },
                                    { err -> errorMessage = err }
                                )
                            },
                            enabled = !busy && identifier.isNotBlank(),
                            modifier = Modifier.testTag("forgot_send_whatsapp_otp_button")
                        ) {
                            Text(if (busy) "Sending..." else "Send OTP")
                        }
                    } else {
                        Button(
                            onClick = {
                                errorMessage = null
                                onVerifyResetWhatsAppOtp(
                                    targetAcc,
                                    resetOtpCode,
                                    { matched -> verifiedAccount = matched },
                                    { err -> errorMessage = err }
                                )
                            },
                            enabled = !busy && resetOtpCode.length == expectedLen,
                            modifier = Modifier.testTag("forgot_verify_whatsapp_otp_button")
                        ) {
                            Text(if (busy) "Verifying..." else "Verify OTP")
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            errorMessage = null
                            onVerifyByPin(
                                identifier,
                                pinCode,
                                { matched -> verifiedAccount = matched },
                                { err -> errorMessage = err }
                            )
                        },
                        enabled = !busy,
                        modifier = Modifier.testTag("forgot_verify_button")
                    ) {
                        Text(if (busy) "Verifying..." else "Verify Account")
                    }
                }
            } else {
                Button(
                    onClick = {
                        errorMessage = null
                        onReset(
                            acc.id,
                            newPassword,
                            confirmPassword,
                            { onPasswordResetComplete(acc.username) },
                            { err -> errorMessage = err }
                        )
                    },
                    enabled = !busy,
                    modifier = Modifier.testTag("forgot_reset_submit_button")
                ) {
                    Text(if (busy) "Updating..." else "Update Password")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
