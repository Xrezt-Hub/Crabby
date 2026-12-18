package com.crabby.studio.data.ai

import com.crabby.studio.data.model.AppSettings
import com.crabby.studio.data.model.CrabbyProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Crabby AI Service:
 * - Connects to Gemini API or OpenAI-compatible API when user supplies an API key in Settings.
 * - Includes a rich built-in offline Luau Assistant engine so Crabby AI works immediately out of the box.
 */
class CrabbyAiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .build()

    suspend fun askCrabby(
        prompt: String,
        settings: AppSettings,
        activeProject: CrabbyProject?
    ): String = withContext(Dispatchers.IO) {
        val apiKey = settings.aiApiKey.trim()
        if (apiKey.isNotEmpty() && settings.aiProvider == "GEMINI") {
            val live = runCatching { callGeminiApi(prompt, apiKey, settings.aiModel, activeProject) }
            if (live.isSuccess) return@withContext live.getOrThrow()
            return@withContext "Crabby couldn't reach Gemini (${live.exceptionOrNull()?.message}). Falling back to Built-in Luau Engine:\n\n" +
                builtInLuauReply(prompt, activeProject)
        }
        if (apiKey.isNotEmpty() && settings.aiProvider == "OPENROUTER") {
            val live = runCatching {
                callOpenAiCompatibleApi(
                    endpoint = "https://openrouter.ai/api/v1/chat/completions",
                    prompt = prompt,
                    apiKey = apiKey,
                    model = settings.aiModel.ifBlank { "meta-llama/llama-3.3-70b-instruct:free" },
                    project = activeProject
                )
            }
            if (live.isSuccess) return@withContext live.getOrThrow()
            return@withContext "Crabby couldn't reach OpenRouter (${live.exceptionOrNull()?.message}). Falling back to Built-in Luau Engine:\n\n" +
                builtInLuauReply(prompt, activeProject)
        }
        if (apiKey.isNotEmpty() && settings.aiProvider == "OPENAI") {
            val live = runCatching {
                callOpenAiCompatibleApi(
                    endpoint = "https://api.openai.com/v1/chat/completions",
                    prompt = prompt,
                    apiKey = apiKey,
                    model = settings.aiModel.ifBlank { "gpt-4o-mini" },
                    project = activeProject
                )
            }
            if (live.isSuccess) return@withContext live.getOrThrow()
            return@withContext "Crabby couldn't reach OpenAI (${live.exceptionOrNull()?.message}). Falling back to Built-in Luau Engine:\n\n" +
                builtInLuauReply(prompt, activeProject)
        }
        builtInLuauReply(prompt, activeProject)
    }

    private fun systemContext(project: CrabbyProject?): String {
        val projInfo = if (project != null) {
            "Active project: '${project.name}' (${project.objects.size} scene objects, ${project.scripts.size} scripts: ${project.scripts.joinToString { it.name }})."
        } else {
            "No active project selected."
        }
        return "You are Crabby AI, a friendly, expert Roblox Luau developer assistant inside the Crabby mobile Studio app. Write clean, modern Luau (using task.wait, task.spawn, typed parameters where helpful). Put all Luau code in ```lua ... ``` fenced blocks. $projInfo"
    }

    private fun callGeminiApi(prompt: String, apiKey: String, model: String, project: CrabbyProject?): String {
        val safeModel = model.ifBlank { "gemini-2.0-flash" }
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent?key=$apiKey"
        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemContext(project))))
            })
            put("contents", JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            }))
        }

        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val root = JSONObject(body)
            val candidates = root.getJSONArray("candidates")
            val content = candidates.getJSONObject(0).getJSONObject("content")
            return content.getJSONArray("parts").getJSONObject(0).getString("text")
        }
    }

    private fun callOpenAiCompatibleApi(
        endpoint: String,
        prompt: String,
        apiKey: String,
        model: String,
        project: CrabbyProject?
    ): String {
        val payload = JSONObject().apply {
            put("model", model)
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemContext(project)))
                put(JSONObject().put("role", "user").put("content", prompt))
            })
        }
        val req = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("HTTP-Referer", "https://github.com/Xrezt-Hub/Crabby")
            .addHeader("X-Title", "Crabby Studio")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val root = JSONObject(body)
            return root.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
        }
    }

    private fun builtInLuauReply(prompt: String, project: CrabbyProject?): String {
        val q = prompt.lowercase()
        return when {
            q.contains("datastore") || q.contains("save") || q.contains("leaderstats") -> """
Here's a safe **DataStoreService + Leaderstats** script with `pcall` retries and auto-save on `BindToClose`:

```lua
local Players = game:GetService("Players")
local DataStoreService = game:GetService("DataStoreService")
local playerStore = DataStoreService:GetDataStore("CrabbyPlayerData_v1")

local function savePlayerData(player: Player)
    local leaderstats = player:FindFirstChild("leaderstats")
    if not leaderstats then return end

    local data = {
        Coins = leaderstats.Coins.Value,
        Level = leaderstats.Level.Value,
    }
    local ok, err = pcall(function()
        playerStore:SetAsync("Player_" .. player.UserId, data)
    end)
    if not ok then
        warn("[CrabbySave] Failed for " .. player.Name .. ": " .. tostring(err))
    end
end

Players.PlayerAdded:Connect(function(player)
    local leaderstats = Instance.new("Folder")
    leaderstats.Name = "leaderstats"
    leaderstats.Parent = player

    local coins = Instance.new("IntValue")
    coins.Name = "Coins"
    coins.Parent = leaderstats

    local level = Instance.new("IntValue")
    level.Name = "Level"
    level.Value = 1
    level.Parent = leaderstats

    local ok, saved = pcall(function()
        return playerStore:GetAsync("Player_" .. player.UserId)
    end)
    if ok and saved then
        coins.Value = saved.Coins or 0
        level.Value = saved.Level or 1
    end
end)

Players.PlayerRemoving:Connect(savePlayerData)

game:BindToClose(function()
    for _, player in ipairs(Players:GetPlayers()) do
        savePlayerData(player)
    end
end)
```

Place this in **ServerScriptService** and enable **API Services** in Game Settings when publishing on Roblox Studio.
            """.trimIndent()

            q.contains("ui") || q.contains("gui") || q.contains("button") || q.contains("shop") || q.contains("tween") -> """
Here's a smooth **TweenService Shop / Panel UI** LocalScript you can drop into **StarterPlayerScripts**:

```lua
local Players = game:GetService("Players")
local TweenService = game:GetService("TweenService")

local player = Players.LocalPlayer
local screenGui = Instance.new("ScreenGui")
screenGui.Name = "CrabbyHUD"
screenGui.ResetOnSpawn = false
screenGui.Parent = player:WaitForChild("PlayerGui")

local panel = Instance.new("Frame")
panel.Size = UDim2.fromOffset(300, 180)
panel.Position = UDim2.new(0.5, -150, 1.2, 0)
panel.BackgroundColor3 = Color3.fromRGB(24, 18, 42)
panel.Parent = screenGui

local corner = Instance.new("UICorner")
corner.CornerRadius = UDim.new(0, 16)
corner.Parent = panel

local openBtn = Instance.new("TextButton")
openBtn.Size = UDim2.fromOffset(120, 44)
openBtn.Position = UDim2.new(0, 20, 0.5, -22)
openBtn.BackgroundColor3 = Color3.fromRGB(155, 107, 255)
openBtn.TextColor3 = Color3.fromRGB(20, 10, 40)
openBtn.Font = Enum.Font.GothamBold
openBtn.TextSize = 16
openBtn.Text = "Open Shop"
openBtn.Parent = screenGui

local btnCorner = Instance.new("UICorner")
btnCorner.CornerRadius = UDim.new(0, 22)
btnCorner.Parent = openBtn

local isOpen = false
local tweenInfo = TweenInfo.new(0.35, Enum.EasingStyle.Back, Enum.EasingDirection.Out)

openBtn.MouseButton1Click:Connect(function()
    isOpen = not isOpen
    local targetPos = isOpen and UDim2.new(0.5, -150, 0.5, -90) or UDim2.new(0.5, -150, 1.2, 0)
    TweenService:Create(panel, tweenInfo, { Position = targetPos }):Play()
    openBtn.Text = isOpen and "Close Shop" or "Open Shop"
end)
```

Tap **Insert into Studio** below to add this directly to your active project!
            """.trimIndent()

            q.contains("sprint") || q.contains("stamina") || q.contains("speed") -> """
Here's a responsive **Sprint & Stamina** LocalScript using `UserInputService` and `RunService`:

```lua
local Players = game:GetService("Players")
local UserInputService = game:GetService("UserInputService")
local RunService = game:GetService("RunService")

local WALK_SPEED = 16
local SPRINT_SPEED = 26
local MAX_STAMINA = 100

local player = Players.LocalPlayer
local stamina = MAX_STAMINA
local sprinting = false

UserInputService.InputBegan:Connect(function(input, processed)
    if processed then return end
    if input.KeyCode == Enum.KeyCode.LeftShift then
        sprinting = true
    end
end)

UserInputService.InputEnded:Connect(function(input)
    if input.KeyCode == Enum.KeyCode.LeftShift then
        sprinting = false
    end
end)

RunService.Heartbeat:Connect(function(dt)
    local char = player.Character
    local hum = char and char:FindFirstChildOfClass("Humanoid")
    if not hum then return end

    if sprinting and stamina > 0 and hum.MoveDirection.Magnitude > 0 then
        hum.WalkSpeed = SPRINT_SPEED
        stamina = math.max(0, stamina - 28 * dt)
    else
        hum.WalkSpeed = WALK_SPEED
        stamina = math.min(MAX_STAMINA, stamina + 18 * dt)
    end
end)
```
            """.trimIndent()

            q.contains("coin") || q.contains("collect") || q.contains("pickup") -> """
Here's a clean **Spinning Coin Collector** script with per-coin debounce and respawn:

```lua
local Players = game:GetService("Players")
local coin = script.Parent
local REWARD = 10
local RESPAWN_TIME = 6
local active = true

coin.Touched:Connect(function(hit)
    if not active then return end
    local player = Players:GetPlayerFromCharacter(hit.Parent)
    if not player then return end

    local stats = player:FindFirstChild("leaderstats")
    local coins = stats and stats:FindFirstChild("Coins")
    if coins then
        active = false
        coins.Value += REWARD
        coin.Transparency = 1
        coin.CanCollide = false
        task.wait(RESPAWN_TIME)
        coin.Transparency = 0
        coin.CanCollide = true
        active = true
    end
end)
```
            """.trimIndent()

            q.contains("error") || q.contains("debug") || q.contains("nil") || q.contains("fix") -> """
Let's squash that bug! 🦀 Here are the 3 most common Luau errors and their exact fixes:

1. **`attempt to index nil with '...'`**
   - Cause: Accessing a child before it loads or assuming `FindFirstChild` succeeded.
   - Fix: Use `WaitForChild("Name", 5)` or guard with `if obj then ... end`.

2. **`Infinite yield possible on 'WaitForChild(...)'`**
   - Cause: Typo in object name or the object isn't replicated to the client.
   - Fix: Double-check Explorer capitalization and verify it lives in `ReplicatedStorage` or `Workspace`.

3. **Deprecated `wait()` / `spawn()` lag**
   - Fix: Always use `task.wait()` and `task.spawn()` for frame-accurate scheduling.

```lua
-- Safe child lookup pattern
local function getHumanoid(character: Model?): Humanoid?
    if not character then return nil end
    return character:FindFirstChildOfClass("Humanoid")
end
```

Paste your exact script or tap **Ask Crabby** from the Script Editor and I'll inspect it!
            """.trimIndent()

            q.contains("obby") || q.contains("checkpoint") || q.contains("kill") -> """
Here's a **Kill Brick + Obby Checkpoint** combo for `ServerScriptService`:

```lua
local Players = game:GetService("Players")
local CollectionService = game:GetService("CollectionService")

-- Tag any lava part with "KillBrick"
for _, part in ipairs(CollectionService:GetTagged("KillBrick")) do
    if part:IsA("BasePart") then
        part.Touched:Connect(function(hit)
            local hum = hit.Parent and hit.Parent:FindFirstChildOfClass("Humanoid")
            if hum and hum.Health > 0 then
                hum.Health = 0
            end
        end)
    end
end
```

Add parts in Crabby's **3D Viewport**, export as `.rbxlx`, and your obby is ready to playtest!
            """.trimIndent()

            q.contains("idea") || q.contains("game") -> """
Here are **3 high-retention Roblox game concepts** that are super fun to prototype in Crabby:

1. **Gravity Flip Obby** — Players tap to invert gravity between purple neon platforms, racing ghosts for best times.
2. **Sky Island Salvage Tycoon** — Catch drifting meteors with a grapple beam, smelt shards on conveyors, and upgrade floating islands.
3. **Micro Arena Tag** — 60-second rounds in a compact arena with dash pads, bounce wedges, and random powerup orbs.

Tell me which one you like and I'll generate the full starter Luau scripts for it!
            """.trimIndent()

            else -> {
                val projNote = if (project != null) {
                    "I see you're working on **${project.name}** (${project.objects.size} objects, ${project.scripts.size} scripts)."
                } else {
                    "Open or create a project in **Studio** anytime to insert my scripts with one tap."
                }
                """
Hey! 🦀 $projNote

Here's a clean starter Luau module pattern you can adapt for your request:

```lua
-- Crabby Modular System Template
local ReplicatedStorage = game:GetService("ReplicatedStorage")
local Players = game:GetService("Players")

local GameSystem = {}

function GameSystem.Init()
    Players.PlayerAdded:Connect(function(player)
        print("[Crabby] Initialized session for " .. player.Name)
    end)
end

return GameSystem
```

Try asking me specifically for:
- **"Write a DataStore leaderstats script"**
- **"Create a TweenService shop UI"**
- **"Make a sprint and stamina system"**
- **"Build a coin collector script"**
- **"Help me debug an attempt to index nil error"**

Tip: Add your own Gemini or OpenAI API key in **Settings → Crabby AI** to unlock full cloud LLM reasoning alongside this built-in Luau engine!
                """.trimIndent()
            }
        }
    }

    companion object {
        fun extractFirstLuaBlock(markdown: String): String? {
            val regex = Regex("```(?:lua|luau)?\\s*\\n([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
            return regex.find(markdown)?.groupValues?.getOrNull(1)?.trim()
        }
    }
}
