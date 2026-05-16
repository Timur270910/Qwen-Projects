package com.aiagent.client.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aiagent.client.domain.model.FileNode
import com.aiagent.client.domain.service.CommandInterpreter
import com.aiagent.client.domain.service.VirtualFileSystem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProjectUiState(
    val fileTree: List<FileNode> = emptyList(),
    val currentPath: String = "/",
    val consoleOutput: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ProjectViewModel @Inject constructor(
    private val virtualFileSystem: VirtualFileSystem,
    private val commandInterpreter: CommandInterpreter
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectUiState())
    val uiState: StateFlow<ProjectUiState> = _uiState.asStateFlow()

    init {
        observeVfsState()
    }

    private fun observeVfsState() {
        viewModelScope.launch {
            virtualFileSystem.fileTreeState.collect { files ->
                _uiState.value = _uiState.value.copy(fileTree = files)
            }
        }
        viewModelScope.launch {
            virtualFileSystem.currentPathState.collect { path ->
                _uiState.value = _uiState.value.copy(currentPath = path)
            }
        }
    }

    fun executeCommand(command: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val result = commandInterpreter.execute(command)
                _uiState.value = _uiState.value.copy(
                    consoleOutput = if (result.isNotEmpty()) {
                        "${_uiState.value.consoleOutput}\n> $command\n$result"
                    } else {
                        _uiState.value.consoleOutput
                    },
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message,
                    isLoading = false
                )
            }
        }
    }

    fun clearConsole() {
        _uiState.value = _uiState.value.copy(consoleOutput = "")
    }

    fun readFile(path: String): Result<String> {
        return virtualFileSystem.readFile(path)
    }

    fun writeFile(path: String, content: String): Result<Unit> {
        return virtualFileSystem.writeFile(path, content)
    }

    fun createFile(name: String, content: String = ""): Result<Unit> {
        return virtualFileSystem.createFile(name, content)
    }

    fun createFolder(name: String): Result<Unit> {
        return virtualFileSystem.createFolder(name)
    }

    fun deleteFile(path: String): Result<Unit> {
        return virtualFileSystem.delete(path)
    }

    fun changeDirectory(path: String): Result<Unit> {
        return virtualFileSystem.changeDirectory(path)
    }

    fun getCurrentPath(): String = virtualFileSystem.getCurrentPath()

    fun getEntireTree() = virtualFileSystem.getEntireTree()
}
