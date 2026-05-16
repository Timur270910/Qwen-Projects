package com.aiagent.client.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aiagent.client.domain.model.FileNode
import com.aiagent.client.domain.model.FileNodeImpl
import com.aiagent.client.domain.model.FolderNode
import com.aiagent.client.ui.viewmodels.ProjectViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerScreen(
    viewModel: ProjectViewModel = hiltViewModel(),
    onFileClick: (String) -> Unit,
    onFolderClick: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showCreateFileDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("") }
    var newFolderName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Breadcrumbs navigation
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Root",
                    modifier = Modifier
                        .clickable { viewModel.changeDirectory("/") }
                        .size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                
                val pathParts = uiState.currentPath.trim('/').split("/").filter { it.isNotEmpty() }
                var accumulatedPath = ""
                pathParts.forEachIndexed { index, part ->
                    Text("/", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    accumulatedPath += "/$part"
                    Text(
                        text = part,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.clickable { 
                            viewModel.changeDirectory(accumulatedPath)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (index == pathParts.lastIndex) 
                            MaterialTheme.colorScheme.primary 
                        else 
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // File list
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(uiState.fileTree) { node ->
                FileListItem(
                    node = node,
                    onClick = {
                        when (node) {
                            is FolderNode -> onFolderClick(node.path)
                            is FileNodeImpl -> onFileClick(node.path)
                        }
                    },
                    onLongClick = {
                        viewModel.deleteFile(node.path)
                    }
                )
            }
            
            if (uiState.fileTree.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Нет файлов",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Action buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showCreateFileDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Создать файл")
            }
            
            OutlinedButton(
                onClick = { showCreateFolderDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Создать папку")
            }
        }
    }

    // Create File Dialog
    if (showCreateFileDialog) {
        AlertDialog(
            onDismissRequest = { 
                showCreateFileDialog = false
                newFileName = ""
            },
            title = { Text("Создать файл") },
            text = {
                OutlinedTextField(
                    value = newFileName,
                    onValueChange = { newFileName = it },
                    label = { Text("Имя файла") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newFileName.isNotBlank()) {
                            viewModel.createFile(newFileName)
                            showCreateFileDialog = false
                            newFileName = ""
                        }
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showCreateFileDialog = false
                    newFileName = ""
                }) {
                    Text("Отмена")
                }
            }
        )
    }

    // Create Folder Dialog
    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = { 
                showCreateFolderDialog = false
                newFolderName = ""
            },
            title = { Text("Создать папку") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Имя папки") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newFolderName.isNotBlank()) {
                            viewModel.createFolder(newFolderName)
                            showCreateFolderDialog = false
                            newFolderName = ""
                        }
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showCreateFolderDialog = false
                    newFolderName = ""
                }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun FileListItem(
    node: FileNode,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        onClick = onClick,
        onLongClick = onLongClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (node is FolderNode) Icons.Default.Folder else Icons.Default.Description,
                contentDescription = null,
                tint = if (node is FolderNode) 
                    MaterialTheme.colorScheme.primary 
                else 
                    MaterialTheme.colorScheme.secondary
            )
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (node is FileNodeImpl) {
                    Text(
                        text = "${node.content.length} байт",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
