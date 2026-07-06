package com.example.kidslauncher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.kidslauncher.model.AppInfo
import kotlinx.coroutines.launch

@Composable
fun ParentSettingsScreen(
    installedApps: List<AppInfo>,
    savedAllowedPackages: Set<String>,
    temporaryAllowanceMinutes: Int,
    onSave: suspend (Set<String>, Int) -> Unit,
    onChangePin: suspend (String, String) -> Boolean,
    onOpenHomeSettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var searchText by rememberSaveable { mutableStateOf("") }
    var selectedPackages by remember { mutableStateOf(savedAllowedPackages) }
    var allowanceMinutes by remember { mutableIntStateOf(temporaryAllowanceMinutes) }
    var currentPin by rememberSaveable { mutableStateOf("") }
    var newPin by rememberSaveable { mutableStateOf("") }
    var confirmPin by rememberSaveable { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(savedAllowedPackages) {
        selectedPackages = savedAllowedPackages
    }

    LaunchedEffect(temporaryAllowanceMinutes) {
        allowanceMinutes = temporaryAllowanceMinutes
    }

    val filteredApps by remember(installedApps, searchText) {
        derivedStateOf {
            val keyword = searchText.trim()
            if (keyword.isEmpty()) {
                installedApps
            } else {
                installedApps.filter { app ->
                    app.label.contains(keyword, ignoreCase = true) ||
                        app.packageName.contains(keyword, ignoreCase = true)
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "보호자 설정",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "허용할 앱을 선택하고 저장해 주세요.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    TextButton(onClick = onBack) {
                        Text("닫기")
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    label = { Text("앱 검색") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "일시 허용 시간: ${allowanceMinutes}분",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = allowanceMinutes.toFloat(),
                        onValueChange = { allowanceMinutes = it.toInt().coerceIn(1, 30) },
                        valueRange = 1f..30f,
                        steps = 28,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                saving = true
                                onSave(selectedPackages, allowanceMinutes)
                                message = "저장되었습니다."
                                saving = false
                            }
                        },
                        enabled = !saving,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("저장")
                    }
                    OutlinedButton(
                        onClick = { selectedPackages = emptySet() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("전체 해제")
                    }
                }
                message?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            item {
                Divider()
            }

            item {
                Text(
                    text = "PIN 변경",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = { currentPin = it.filter(Char::isDigit).take(8) },
                        label = { Text("현재 PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter(Char::isDigit).take(8) },
                        label = { Text("새 PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { confirmPin = it.filter(Char::isDigit).take(8) },
                        label = { Text("새 PIN 확인") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                message = when {
                                    newPin.length < 4 -> "새 PIN은 4자리 이상이어야 합니다."
                                    newPin != confirmPin -> "새 PIN 확인이 일치하지 않습니다."
                                    onChangePin(currentPin, newPin) -> {
                                        currentPin = ""
                                        newPin = ""
                                        confirmPin = ""
                                        "PIN이 변경되었습니다."
                                    }
                                    else -> "현재 PIN이 맞지 않습니다."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("PIN 변경")
                    }
                }
            }

            item {
                Divider()
            }

            item {
                Text(
                    text = "시스템 설정",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onOpenHomeSettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("기본 홈 앱 설정")
                    }
                    OutlinedButton(
                        onClick = onOpenUsageAccessSettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Usage Access 권한 설정")
                    }
                    OutlinedButton(
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("접근성 보호 서비스 설정")
                    }
                }
            }

            item {
                Divider()
            }

            item {
                Text(
                    text = "설치된 앱 ${filteredApps.size}개",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            items(filteredApps, key = { it.packageName }) { app ->
                AppPermissionRow(
                    app = app,
                    checked = app.packageName in selectedPackages,
                    onCheckedChange = { checked ->
                        selectedPackages = if (checked) {
                            selectedPackages + app.packageName
                        } else {
                            selectedPackages - app.packageName
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AppPermissionRow(
    app: AppInfo,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AppIconImage(
            icon = app.icon,
            size = 44.dp,
            modifier = Modifier.size(44.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
