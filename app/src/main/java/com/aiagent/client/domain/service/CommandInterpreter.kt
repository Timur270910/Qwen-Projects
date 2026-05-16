package com.aiagent.client.domain.service

import com.aiagent.client.domain.model.FileNodeImpl
import com.aiagent.client.domain.model.FolderNode
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CommandInterpreter @Inject constructor(
    private val virtualFileSystem: VirtualFileSystem
) {
    
    fun execute(command: String): String {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) {
            return ""
        }
        
        val parts = trimmed.split("\\s+".toRegex()).filter { it.isNotEmpty() }
        val cmd = parts.first().lowercase()
        val args = parts.drop(1)
        
        return when (cmd) {
            "ls" -> handleLs(args)
            "mkdir" -> handleMkdir(args)
            "touch" -> handleTouch(args)
            "cat" -> handleCat(args)
            "rm" -> handleRm(args)
            "cd" -> handleCd(args)
            "pwd" -> handlePwd()
            "help" -> handleHelp()
            else -> "Неизвестная команда: $cmd. Введите 'help' для списка команд."
        }
    }
    
    private fun handleLs(args: List<String>): String {
        val path = args.firstOrNull()
        val files = virtualFileSystem.listDir(path)
        
        if (files.isEmpty()) {
            return "(пусто)"
        }
        
        return files.joinToString("\n") { node ->
            val type = if (node is FolderNode) "d" else "-"
            val size = if (node is FileNodeImpl) node.content.length.toString() else "-"
            "$type ${node.name.padEnd(20)} $size"
        }
    }
    
    private fun handleMkdir(args: List<String>): String {
        if (args.isEmpty()) {
            return "Ошибка: укажите имя папки. Использование: mkdir <имя>"
        }
        
        val name = args.first()
        return virtualFileSystem.createFolder(name)
            .fold(
                onSuccess = { "Папка '$name' создана успешно" },
                onFailure = { "Ошибка: ${it.message}" }
            )
    }
    
    private fun handleTouch(args: List<String>): String {
        if (args.isEmpty()) {
            return "Ошибка: укажите имя файла. Использование: touch <имя>"
        }
        
        val name = args.first()
        return virtualFileSystem.createFile(name)
            .fold(
                onSuccess = { "Файл '$name' создан успешно" },
                onFailure = { "Ошибка: ${it.message}" }
            )
    }
    
    private fun handleCat(args: List<String>): String {
        if (args.isEmpty()) {
            return "Ошибка: укажите имя файла. Использование: cat <имя>"
        }
        
        val name = args.first()
        val currentPath = virtualFileSystem.getCurrentPath()
        val filePath = if (name.startsWith("/")) name else "$currentPath/$name"
        
        return virtualFileSystem.readFile(filePath)
            .fold(
                onSuccess = { it },
                onFailure = { "Ошибка: ${it.message}" }
            )
    }
    
    private fun handleRm(args: List<String>): String {
        if (args.isEmpty()) {
            return "Ошибка: укажите имя файла или папки. Использование: rm <имя>"
        }
        
        val name = args.first()
        val currentPath = virtualFileSystem.getCurrentPath()
        val targetPath = if (name.startsWith("/")) name else "$currentPath/$name"
        
        return virtualFileSystem.delete(targetPath)
            .fold(
                onSuccess = { "'$name' удален успешно" },
                onFailure = { "Ошибка: ${it.message}" }
            )
    }
    
    private fun handleCd(args: List<String>): String {
        if (args.isEmpty()) {
            return "Ошибка: укажите путь. Использование: cd <путь>"
        }
        
        val path = args.first()
        return virtualFileSystem.changeDirectory(path)
            .fold(
                onSuccess = { "Переход в: ${virtualFileSystem.getCurrentPath()}" },
                onFailure = { "Ошибка: ${it.message}" }
            )
    }
    
    private fun handlePwd(): String {
        return virtualFileSystem.getCurrentPath()
    }
    
    private fun handleHelp(): String {
        return """
Доступные команды:
  ls [путь]       - Список файлов в директории
  mkdir <имя>     - Создать папку
  touch <имя>     - Создать пустой файл
  cat <имя>       - Показать содержимое файла
  rm <имя>        - Удалить файл или папку
  cd <путь>       - Перейти в директорию (.. для возврата назад)
  pwd             - Показать текущий путь
  help            - Показать эту справку
""".trimIndent()
    }
}
