package com.aiagent.client.domain.service

import com.aiagent.client.domain.model.FileNode
import com.aiagent.client.domain.model.FileNodeImpl
import com.aiagent.client.domain.model.FolderNode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VirtualFileSystem @Inject constructor() {
    
    private val root = FolderNode("root")
    private var currentDirectory: FolderNode = root
    
    private val _fileTreeState = MutableStateFlow<List<FileNode>>(emptyList())
    val fileTreeState: StateFlow<List<FileNode>> = _fileTreeState.asStateFlow()
    
    private val _currentPathState = MutableStateFlow("/")
    val currentPathState: StateFlow<String> = _currentPathState.asStateFlow()
    
    init {
        refreshCurrentDir()
    }
    
    fun getCurrentDirectory(): FolderNode = currentDirectory
    
    fun getCurrentPath(): String = currentDirectory.path
    
    fun listDir(path: String? = null): List<FileNode> {
        val dir = path?.let { 
            val node = root.findNode(it)
            if (node is FolderNode) node else currentDirectory
        } ?: currentDirectory
        
        return dir.children.sortedBy { it.name }
    }
    
    fun createFile(name: String, content: String = ""): Result<Unit> {
        return try {
            val existing = currentDirectory.children.find { it.name == name }
            if (existing != null) {
                Result.failure(Exception("Файл или папка с именем '$name' уже существует"))
            } else {
                val file = FileNodeImpl(name, currentDirectory, content)
                currentDirectory.addNode(file)
                refreshCurrentDir()
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun createFolder(name: String): Result<Unit> {
        return try {
            val existing = currentDirectory.children.find { it.name == name }
            if (existing != null) {
                Result.failure(Exception("Файл или папка с именем '$name' уже существует"))
            } else {
                val folder = FolderNode(name, currentDirectory)
                currentDirectory.addNode(folder)
                refreshCurrentDir()
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun readFile(path: String): Result<String> {
        return try {
            val node = root.findNode(path)
            when (node) {
                is FileNodeImpl -> Result.success(node.content)
                is FolderNode -> Result.failure(Exception("Нельзя прочитать содержимое папки"))
                null -> Result.failure(Exception("Файл не найден: $path"))
                else -> Result.failure(Exception("Неизвестный тип узла"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun writeFile(path: String, content: String): Result<Unit> {
        return try {
            val node = root.findNode(path)
            when (node) {
                is FileNodeImpl -> {
                    node.content = content
                    node.lastModified = System.currentTimeMillis()
                    Result.success(Unit)
                }
                is FolderNode -> Result.failure(Exception("Нельзя записать содержимое в папку"))
                null -> Result.failure(Exception("Файл не найден: $path"))
                else -> Result.failure(Exception("Неизвестный тип узла"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun delete(path: String): Result<Unit> {
        return try {
            val node = root.findNode(path)
            if (node == null) {
                Result.failure(Exception("Файл или папка не найдены: $path"))
            } else {
                val parent = node.parent
                if (parent == null) {
                    Result.failure(Exception("Нельзя удалить корневую директорию"))
                } else {
                    parent.removeNode(node)
                    if (currentDirectory == node) {
                        currentDirectory = parent
                        _currentPathState.value = parent.path
                    }
                    refreshCurrentDir()
                    Result.success(Unit)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun changeDirectory(path: String): Result<Unit> {
        return try {
            if (path == "..") {
                if (currentDirectory.parent != null) {
                    currentDirectory = currentDirectory.parent!!
                    _currentPathState.value = currentDirectory.path
                    refreshCurrentDir()
                }
                Result.success(Unit)
            } else if (path == "/" || path == "root") {
                currentDirectory = root
                _currentPathState.value = "/"
                refreshCurrentDir()
                Result.success(Unit)
            } else {
                val targetPath = if (path.startsWith("/")) path else "${currentDirectory.path}/$path"
                val node = root.findNode(targetPath)
                when (node) {
                    is FolderNode -> {
                        currentDirectory = node
                        _currentPathState.value = node.path
                        refreshCurrentDir()
                        Result.success(Unit)
                    }
                    is FileNodeImpl -> Result.failure(Exception("'$path' - это файл, а не директория"))
                    null -> Result.failure(Exception("Директория не найдена: $path"))
                    else -> Result.failure(Exception("Неизвестный тип узла"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun getEntireTree(): FolderNode = root
    
    private fun refreshCurrentDir() {
        _fileTreeState.value = currentDirectory.children.toList()
    }
}
