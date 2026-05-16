package com.aiagent.client.domain.model

sealed class FileNode(val name: String, val parent: FolderNode?) {
    abstract val path: String
    abstract var lastModified: Long
}

class FileNodeImpl(
    name: String,
    parent: FolderNode?,
    var content: String = ""
) : FileNode(name, parent) {
    override var lastModified: Long = System.currentTimeMillis()
    
    override val path: String
        get() = buildPath()
    
    private fun buildPath(): String {
        return if (parent == null) "/$name"
        else "${parent.path}/$name"
    }
}

class FolderNode(
    name: String,
    parent: FolderNode? = null
) : FileNode(name, parent) {
    override var lastModified: Long = System.currentTimeMillis()
    
    val children: MutableList<FileNode> = mutableListOf()
    
    override val path: String
        get() = buildPath()
    
    private fun buildPath(): String {
        return if (parent == null) "/$name"
        else "${parent.path}/$name"
    }
    
    fun addNode(node: FileNode) {
        children.add(node)
        lastModified = System.currentTimeMillis()
    }
    
    fun removeNode(node: FileNode) {
        children.remove(node)
        lastModified = System.currentTimeMillis()
    }
    
    fun findNode(path: String): FileNode? {
        val parts = path.trim('/').split("/")
        return findNodeRecursive(parts, 0)
    }
    
    private fun findNodeRecursive(parts: List<String>, index: Int): FileNode? {
        if (index >= parts.size) return this
        
        val currentName = parts[index]
        val node = children.find { it.name == currentName }
        
        return when {
            node is FolderNode && index < parts.size - 1 -> 
                node.findNodeRecursive(parts, index + 1)
            index == parts.size - 1 -> node
            else -> null
        }
    }
}
