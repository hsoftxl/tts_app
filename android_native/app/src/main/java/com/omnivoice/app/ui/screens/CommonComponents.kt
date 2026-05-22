package com.omnivoice.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(96.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}

@Composable
fun ErrorDialog(
    error: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Error,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("出错了") },
        text = { Text(error) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("确定")
            }
        }
    )
}

@Composable
fun BottomNavigationBar(
    currentScreen: com.omnivoice.app.viewmodel.Screen,
    onScreenSelected: (com.omnivoice.app.viewmodel.Screen) -> Unit
) {
    NavigationBar {
        NavigationBarItem(
            selected = currentScreen == com.omnivoice.app.viewmodel.Screen.HOME,
            onClick = { onScreenSelected(com.omnivoice.app.viewmodel.Screen.HOME) },
            icon = { Icon(Icons.Default.Home, contentDescription = "首页") },
            label = { Text("首页") }
        )
        NavigationBarItem(
            selected = currentScreen == com.omnivoice.app.viewmodel.Screen.TEMPLATES,
            onClick = { onScreenSelected(com.omnivoice.app.viewmodel.Screen.TEMPLATES) },
            icon = { Icon(Icons.Default.Description, contentDescription = "模板") },
            label = { Text("模板") }
        )
        NavigationBarItem(
            selected = currentScreen == com.omnivoice.app.viewmodel.Screen.AUDIOBOOK,
            onClick = { onScreenSelected(com.omnivoice.app.viewmodel.Screen.AUDIOBOOK) },
            icon = { Icon(Icons.Default.Book, contentDescription = "有声书") },
            label = { Text("有声书") }
        )
        NavigationBarItem(
            selected = currentScreen == com.omnivoice.app.viewmodel.Screen.SETTINGS,
            onClick = { onScreenSelected(com.omnivoice.app.viewmodel.Screen.SETTINGS) },
            icon = { Icon(Icons.Default.Settings, contentDescription = "设置") },
            label = { Text("设置") }
        )
    }
}
