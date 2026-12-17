package com.crabby.studio.data.mcp

import com.crabby.studio.data.model.CrabbyProject
import com.crabby.studio.data.model.McpLogEntry
import com.crabby.studio.data.model.PartMaterial
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.ScriptType
import com.crabby.studio.data.model.Vec3
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket

/**
 * Native on-device Model Context Protocol (MCP) JSON-RPC 2.0 Streamable HTTP Server.
 * Exposes live Crabby Studio tools to Claude, Gemini, and ChatGPT MCP connectors.
 */
class CrabbyMcpServer(
    private val scope: CoroutineScope,
    private val getProjects: () -> List<CrabbyProject>,
    private val getActiveProject: () -> CrabbyProject?,
    private val onCreatePart: (name: String, className: SceneClassName, pos: Vec3, size: Vec3, colorHex: Long, material: PartMaterial) -> SceneObject?,
    private val onDeleteObject: (objectId: String) -> Boolean,
    private val onWriteScript: (name: String, type: ScriptType, content: String) -> String,
    private val onLog: (McpLogEntry) -> Unit
) {

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    @Volatile
    var isRunning: Boolean = false
        private set

    @Volatile
    private var activeToken: String = ""

    fun start(port: Int, authToken: String): Result<Int> {
        stop()
        activeToken = authToken.trim()
        return runCatching {
            val socket = ServerSocket(port)
            serverSocket = socket
            isRunning = true

            acceptJob = scope.launch(Dispatchers.IO) {
                while (isActive && !socket.isClosed) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    launch(Dispatchers.IO) {
                        handleClient(client)
                    }
                }
            }
            onLog(McpLogEntry(clientLabel = "System", method = "server/start", summary = "MCP HTTP server listening on port $port", success = true))
            port
        }.onFailure { err ->
            isRunning = false
            onLog(McpLogEntry(clientLabel = "System", method = "server/error", summary = "Failed to bind port $port: ${err.message}", success = false))
        }
    }

    fun stop() {
        isRunning = false
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    /**
     * Executes a JSON-RPC 2.0 MCP payload directly (used both by HTTP requests and the in-app live tester).
     */
    fun processJsonRpc(rawJson: String, clientLabel: String = "MCP Client"): String {
        return try {
            val req = JSONObject(rawJson)
            val id = req.opt("id")
            val method = req.optString("method", "")
            val params = req.optJSONObject("params") ?: JSONObject()

            when (method) {
                "initialize" -> {
                    val result = JSONObject().apply {
                        put("protocolVersion", "2024-11-05")
                        put("capabilities", JSONObject().apply {
                            put("tools", JSONObject().put("listChanged", true))
                        })
                        put("serverInfo", JSONObject().apply {
                            put("name", "crabby-studio-mcp")
                            put("version", "1.0.0")
                        })
                    }
                    onLog(McpLogEntry(clientLabel = clientLabel, method = "initialize", summary = "Handshake accepted", success = true))
                    jsonRpcSuccess(id, result)
                }

                "notifications/initialized", "ping" -> {
                    jsonRpcSuccess(id, JSONObject())
                }

                "tools/list" -> {
                    onLog(McpLogEntry(clientLabel = clientLabel, method = "tools/list", summary = "Returned 7 Crabby Studio tools", success = true))
                    jsonRpcSuccess(id, JSONObject().put("tools", buildToolManifest()))
                }

                "tools/call" -> {
                    val toolName = params.optString("name", "")
                    val args = params.optJSONObject("arguments") ?: JSONObject()
                    val toolResult = executeTool(toolName, args, clientLabel)
                    jsonRpcSuccess(id, toolResult)
                }

                else -> {
                    onLog(McpLogEntry(clientLabel = clientLabel, method = method, summary = "Unsupported method", success = false))
                    jsonRpcError(id, -32601, "Method not found: $method")
                }
            }
        } catch (e: Exception) {
            onLog(McpLogEntry(clientLabel = clientLabel, method = "parse_error", summary = e.message ?: "Invalid JSON", success = false))
            jsonRpcError(null, -32700, "Parse error: ${e.message}")
        }
    }

    private fun executeTool(name: String, args: JSONObject, clientLabel: String): JSONObject {
        val text = when (name) {
            "list_projects" -> {
                val arr = JSONArray()
                getProjects().forEach { p ->
                    arr.put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("template", p.template)
                        put("objects", p.objects.size)
                        put("scripts", p.scripts.size)
                    })
                }
                onLog(McpLogEntry(clientLabel = clientLabel, method = "list_projects", summary = "Listed ${arr.length()} projects", success = true))
                arr.toString(2)
            }

            "get_active_project" -> {
                val proj = getActiveProject()
                if (proj == null) {
                    "No active project is open in Crabby Studio."
                } else {
                    val obj = JSONObject().apply {
                        put("id", proj.id)
                        put("name", proj.name)
                        put("template", proj.template)
                        put("objects", JSONArray().apply {
                            proj.objects.forEach { o ->
                                put(JSONObject().apply {
                                    put("id", o.id)
                                    put("name", o.name)
                                    put("className", o.className.name)
                                    put("position", listOf(o.position.x, o.position.y, o.position.z))
                                    put("size", listOf(o.size.x, o.size.y, o.size.z))
                                    put("material", o.material.name)
                                })
                            }
                        })
                        put("scripts", JSONArray().apply {
                            proj.scripts.forEach { s ->
                                put(JSONObject().apply {
                                    put("id", s.id)
                                    put("name", s.name)
                                    put("type", s.type.name)
                                    put("lines", s.content.lines().size)
                                })
                            }
                        })
                    }
                    onLog(McpLogEntry(clientLabel = clientLabel, method = "get_active_project", summary = "Read '${proj.name}'", success = true))
                    obj.toString(2)
                }
            }

            "create_part" -> {
                val partName = args.optString("name", "McpPart")
                val classStr = args.optString("className", "Part")
                val cls = SceneClassName.entries.firstOrNull { it.name.equals(classStr, ignoreCase = true) } ?: SceneClassName.Part
                val pos = Vec3(
                    args.optDouble("x", 0.0).toFloat(),
                    args.optDouble("y", 3.0).toFloat(),
                    args.optDouble("z", -4.0).toFloat()
                )
                val size = Vec3(
                    args.optDouble("sizeX", 4.0).toFloat().coerceAtLeast(0.5f),
                    args.optDouble("sizeY", 2.0).toFloat().coerceAtLeast(0.5f),
                    args.optDouble("sizeZ", 4.0).toFloat().coerceAtLeast(0.5f)
                )
                val colorStr = args.optString("colorHex", "#9B6BFF").removePrefix("#")
                val colorHex = (0xFF000000L or (colorStr.toLongOrNull(16) ?: 0x9B6BFFL))
                val matStr = args.optString("material", "SmoothPlastic")
                val mat = PartMaterial.entries.firstOrNull { it.name.equals(matStr, ignoreCase = true) } ?: PartMaterial.SmoothPlastic

                val created = onCreatePart(partName, cls, pos, size, colorHex, mat)
                if (created != null) {
                    onLog(McpLogEntry(clientLabel = clientLabel, method = "create_part", summary = "Spawned ${created.name} (${cls.displayName})", success = true))
                    "Created ${created.className.displayName} '${created.name}' (id=${created.id}) at (${pos.x}, ${pos.y}, ${pos.z})."
                } else {
                    "Failed to create part: no active project."
                }
            }

            "delete_object" -> {
                val objId = args.optString("objectId", "")
                val ok = onDeleteObject(objId)
                onLog(McpLogEntry(clientLabel = clientLabel, method = "delete_object", summary = if (ok) "Deleted $objId" else "Not found", success = ok))
                if (ok) "Deleted object $objId." else "Object '$objId' not found."
            }

            "list_scripts" -> {
                val proj = getActiveProject()
                val arr = JSONArray()
                proj?.scripts?.forEach { s ->
                    arr.put(JSONObject().put("id", s.id).put("name", s.name).put("type", s.type.name))
                }
                onLog(McpLogEntry(clientLabel = clientLabel, method = "list_scripts", summary = "Listed ${arr.length()} scripts", success = true))
                arr.toString(2)
            }

            "read_script" -> {
                val scriptName = args.optString("name", "")
                val script = getActiveProject()?.scripts?.firstOrNull { it.name.equals(scriptName, ignoreCase = true) || it.id == scriptName }
                onLog(McpLogEntry(clientLabel = clientLabel, method = "read_script", summary = script?.name ?: "Not found", success = script != null))
                script?.content ?: "Script '$scriptName' not found in active project."
            }

            "write_script" -> {
                val scriptName = args.optString("name", "McpScript")
                val typeStr = args.optString("type", "Script")
                val type = ScriptType.entries.firstOrNull { it.name.equals(typeStr, ignoreCase = true) } ?: ScriptType.Script
                val content = args.optString("content", "")
                val msg = onWriteScript(scriptName, type, content)
                onLog(McpLogEntry(clientLabel = clientLabel, method = "write_script", summary = "Saved $scriptName.lua", success = true))
                msg
            }

            else -> {
                onLog(McpLogEntry(clientLabel = clientLabel, method = "tools/call", summary = "Unknown tool: $name", success = false))
                "Unknown tool: $name"
            }
        }

        return JSONObject().put(
            "content",
            JSONArray().put(JSONObject().put("type", "text").put("text", text))
        )
    }

    private fun buildToolManifest(): JSONArray {
        fun tool(name: String, desc: String, props: JSONObject = JSONObject(), required: List<String> = emptyList()): JSONObject {
            return JSONObject().apply {
                put("name", name)
                put("description", desc)
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", props)
                    if (required.isNotEmpty()) put("required", JSONArray(required))
                })
            }
        }

        return JSONArray().apply {
            put(tool("list_projects", "List all Roblox projects stored in Crabby Studio."))
            put(tool("get_active_project", "Inspect the currently active project's 3D Workspace objects and Luau scripts."))
            put(
                tool(
                    name = "create_part",
                    desc = "Create a 3D Part, SpherePart, CylinderPart, WedgePart, SpawnLocation, Model, or Folder in Crabby Studio.",
                    props = JSONObject().apply {
                        put("name", JSONObject().put("type", "string"))
                        put("className", JSONObject().put("type", "string"))
                        put("x", JSONObject().put("type", "number"))
                        put("y", JSONObject().put("type", "number"))
                        put("z", JSONObject().put("type", "number"))
                        put("sizeX", JSONObject().put("type", "number"))
                        put("sizeY", JSONObject().put("type", "number"))
                        put("sizeZ", JSONObject().put("type", "number"))
                        put("colorHex", JSONObject().put("type", "string"))
                        put("material", JSONObject().put("type", "string"))
                    },
                    required = listOf("name")
                )
            )
            put(
                tool(
                    name = "delete_object",
                    desc = "Delete a 3D object by its ID from the active project.",
                    props = JSONObject().put("objectId", JSONObject().put("type", "string")),
                    required = listOf("objectId")
                )
            )
            put(tool("list_scripts", "List all Luau scripts in the active Crabby project."))
            put(
                tool(
                    name = "read_script",
                    desc = "Read the full Luau source code of a script by name or ID.",
                    props = JSONObject().put("name", JSONObject().put("type", "string")),
                    required = listOf("name")
                )
            )
            put(
                tool(
                    name = "write_script",
                    desc = "Create or update a Luau script (Script, LocalScript, or ModuleScript) in the active Crabby project.",
                    props = JSONObject().apply {
                        put("name", JSONObject().put("type", "string"))
                        put("type", JSONObject().put("type", "string"))
                        put("content", JSONObject().put("type", "string"))
                    },
                    required = listOf("name", "content")
                )
            )
        }
    }

    private fun handleClient(socket: Socket) {
        socket.use { s ->
            s.soTimeout = 10_000
            val input = BufferedInputStream(s.getInputStream())
            val rawHeader = readUntilHeaderEnd(input) ?: return
            val lines = rawHeader.split("\r\n")
            val requestLine = lines.firstOrNull()?.split(" ") ?: return
            val httpMethod = requestLine.getOrNull(0) ?: return
            val path = requestLine.getOrNull(1)?.substringBefore("?") ?: "/"

            val headers = mutableMapOf<String, String>()
            lines.drop(1).forEach { line ->
                val idx = line.indexOf(':')
                if (idx > 0) {
                    headers[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
                }
            }

            if (httpMethod == "OPTIONS") {
                sendHttp(s, 204, "No Content", "")
                return
            }

            val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
            val bodyBytes = ByteArray(contentLength.coerceIn(0, 512_000))
            var readTotal = 0
            while (readTotal < bodyBytes.size) {
                val n = input.read(bodyBytes, readTotal, bodyBytes.size - readTotal)
                if (n <= 0) break
                readTotal += n
            }
            val bodyStr = String(bodyBytes, 0, readTotal, Charsets.UTF_8)

            // Detect client label from User-Agent / headers
            val ua = headers["user-agent"].orEmpty().lowercase()
            val clientLabel = when {
                ua.contains("claude") || ua.contains("anthropic") -> "Claude"
                ua.contains("openai") || ua.contains("chatgpt") -> "ChatGPT"
                ua.contains("gemini") || ua.contains("google") -> "Gemini"
                else -> "MCP Client"
            }

            // Health check (unauthenticated)
            if (httpMethod == "GET" && (path == "/" || path == "/health")) {
                val health = JSONObject().apply {
                    put("status", "ok")
                    put("server", "crabby-studio-mcp")
                    put("version", "1.0.0")
                    put("activeProject", getActiveProject()?.name ?: JSONObject.NULL)
                }
                sendHttp(s, 200, "OK", health.toString())
                return
            }

            // Optional Bearer token check
            if (activeToken.isNotEmpty()) {
                val auth = headers["authorization"].orEmpty()
                if (auth != "Bearer $activeToken") {
                    sendHttp(s, 401, "Unauthorized", """{"error":"Invalid or missing Bearer token"}""")
                    return
                }
            }

            if (httpMethod == "POST" && (path == "/mcp" || path == "/messages" || path == "/")) {
                val resp = processJsonRpc(bodyStr, clientLabel)
                sendHttp(s, 200, "OK", resp)
            } else {
                sendHttp(s, 404, "Not Found", """{"error":"Use POST /mcp for MCP JSON-RPC 2.0"}""")
            }
        }
    }

    private fun readUntilHeaderEnd(input: BufferedInputStream): String? {
        val baos = ByteArrayOutputStream()
        var prev1 = -1; var prev2 = -1; var prev3 = -1
        while (baos.size() < 16_384) {
            val b = input.read()
            if (b == -1) break
            baos.write(b)
            if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) {
                return baos.toString("UTF-8")
            }
            prev3 = prev2; prev2 = prev1; prev1 = b
        }
        return if (baos.size() > 0) baos.toString("UTF-8") else null
    }

    private fun sendHttp(socket: Socket, code: Int, statusText: String, jsonBody: String) {
        val bytes = jsonBody.toByteArray(Charsets.UTF_8)
        val header = buildString {
            append("HTTP/1.1 $code $statusText\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Headers: Content-Type, Authorization, Mcp-Session-Id\r\n")
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            append("Connection: close\r\n\r\n")
        }
        val out = socket.getOutputStream()
        out.write(header.toByteArray(Charsets.UTF_8))
        out.write(bytes)
        out.flush()
    }

    private fun jsonRpcSuccess(id: Any?, result: JSONObject): String {
        return JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", id ?: JSONObject.NULL)
            put("result", result)
        }.toString()
    }

    private fun jsonRpcError(id: Any?, code: Int, message: String): String {
        return JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", id ?: JSONObject.NULL)
            put("error", JSONObject().put("code", code).put("message", message))
        }.toString()
    }

    companion object {
        fun getLocalLanIp(): String {
            return runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces()
                while (interfaces.hasMoreElements()) {
                    val iface = interfaces.nextElement()
                    if (!iface.isUp || iface.isLoopback) continue
                    val addrs = iface.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            return@runCatching addr.hostAddress ?: "127.0.0.1"
                        }
                    }
                }
                "127.0.0.1"
            }.getOrDefault("127.0.0.1")
        }

        fun buildClaudeDesktopConfig(endpointUrl: String, token: String): String = """{
  "mcpServers": {
    "crabby-studio": {
      "command": "npx",
      "args": [
        "-y",
        "mcp-remote",
        "$endpointUrl",
        "--header",
        "Authorization: Bearer $token"
      ]
    }
  }
}"""

        fun buildGeminiMcpConfig(endpointUrl: String, token: String): String = """{
  "mcpServers": {
    "crabby-studio": {
      "httpUrl": "$endpointUrl",
      "headers": {
        "Authorization": "Bearer $token"
      }
    }
  }
}"""

        fun buildChatGptConnectorSummary(endpointUrl: String, token: String): String = """Connector Name: Crabby Studio MCP
Transport: Streamable HTTP (JSON-RPC 2.0)
Server URL: $endpointUrl
Authentication: Bearer Token
Header: Authorization: Bearer $token"""
    }
}
