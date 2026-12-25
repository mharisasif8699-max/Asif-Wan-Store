package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BorderGold
import com.example.ui.theme.CardElevated
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun PortalLoginScreen(
    onAdminLogin: (String) -> Unit,
    onCustomerLogin: (String) -> Unit
) {
    var adminPassword by remember { mutableStateOf("") }
    var customerCode by remember { mutableStateOf("") }

    StoreCard {
        Text(
            text = stringResource(R.string.portal_title),
            style = MaterialTheme.typography.titleLarge,
            color = GoldPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(14.dp))

        BoxWithConstraints {
            val isWide = maxWidth >= 600.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AdminLoginBox(
                        password = adminPassword,
                        onPasswordChange = { adminPassword = it },
                        onSubmit = {
                            onAdminLogin(adminPassword)
                            adminPassword = ""
                        },
                        modifier = Modifier.weight(1f)
                    )
                    CustomerLoginBox(
                        code = customerCode,
                        onCodeChange = { customerCode = it },
                        onSubmit = {
                            onCustomerLogin(customerCode)
                            customerCode = ""
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    AdminLoginBox(
                        password = adminPassword,
                        onPasswordChange = { adminPassword = it },
                        onSubmit = {
                            onAdminLogin(adminPassword)
                            adminPassword = ""
                        }
                    )
                    CustomerLoginBox(
                        code = customerCode,
                        onCodeChange = { customerCode = it },
                        onSubmit = {
                            onCustomerLogin(customerCode)
                            customerCode = ""
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminLoginBox(
    password: String,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CardElevated,
        border = BorderStroke(1.dp, BorderGold)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.admin_login_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.admin_login_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            Spacer(Modifier.height(10.dp))
            StoreTextField(
                value = password,
                onValueChange = onPasswordChange,
                label = stringResource(R.string.admin_password_hint),
                isPassword = true,
                modifier = Modifier.testTag("admin_password_input")
            )
            Spacer(Modifier.height(10.dp))
            GoldPrimaryButton(
                text = stringResource(R.string.admin_login_btn),
                onClick = onSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_login_button")
            )
        }
    }
}

@Composable
private fun CustomerLoginBox(
    code: String,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CardElevated,
        border = BorderStroke(1.dp, BorderGold)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PersonPin,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.customer_login_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.customer_login_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            Spacer(Modifier.height(10.dp))
            StoreTextField(
                value = code,
                onValueChange = onCodeChange,
                label = stringResource(R.string.customer_code_hint),
                keyboardType = KeyboardType.Number,
                modifier = Modifier.testTag("customer_code_input")
            )
            Spacer(Modifier.height(10.dp))
            GoldPrimaryButton(
                text = stringResource(R.string.customer_login_btn),
                onClick = onSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_login_button")
            )
        }
    }
}
