package com.crabby.studio.data.catalog

import com.crabby.studio.data.model.Lesson
import com.crabby.studio.data.model.LessonSection
import com.crabby.studio.data.model.MarketplaceAsset
import com.crabby.studio.data.model.MarketplaceCategory
import com.crabby.studio.data.model.PartMaterial
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.ScriptType
import com.crabby.studio.data.model.Vec3

object CrabbyCatalog {

    val marketplaceAssets: List<MarketplaceAsset> = listOf(
        MarketplaceAsset(
            id = "mk_neon_arch",
            title = "Amethyst Portal Arch",
            creator = "Crabby Studio Team",
            category = MarketplaceCategory.MODELS,
            rating = 4.9f,
            installs = 4820,
            description = "A sleek 3-part glowing purple portal archway ready for obby finishes, hub lobbies, or teleport zones.",
            tags = listOf("Portal", "Neon", "Lobby", "Sci-Fi"),
            sourceBadge = "Crabby Official",
            previewColorHex = 0xFF9B6BFFL,
            prefabObjects = listOf(
                SceneObject(name = "Portal_LeftPillar", className = SceneClassName.Part, position = Vec3(-4f, 4f, -6f), size = Vec3(1.5f, 8f, 1.5f), colorHex = 0xFF342952L, material = PartMaterial.Metal),
                SceneObject(name = "Portal_RightPillar", className = SceneClassName.Part, position = Vec3(4f, 4f, -6f), size = Vec3(1.5f, 8f, 1.5f), colorHex = 0xFF342952L, material = PartMaterial.Metal),
                SceneObject(name = "Portal_TopBeam", className = SceneClassName.Part, position = Vec3(0f, 8.5f, -6f), size = Vec3(9.5f, 1.5f, 1.8f), colorHex = 0xFF9B6BFFL, material = PartMaterial.Neon),
                SceneObject(name = "Portal_EnergyCore", className = SceneClassName.Part, position = Vec3(0f, 4f, -6f), size = Vec3(6.5f, 7f, 0.4f), colorHex = 0xFFCDB4FFL, material = PartMaterial.Glass, canCollide = false, transparency = 0.45f)
            )
        ),
        MarketplaceAsset(
            id = "mk_datastore_kit",
            title = "Safe DataStore + Leaderstats",
            creator = "LuauCraft",
            category = MarketplaceCategory.SCRIPTS,
            rating = 4.8f,
            installs = 9140,
            description = "Production-ready server script that loads and saves Coins and Level using pcall protection and BindToClose.",
            tags = listOf("DataStore", "Leaderstats", "Server"),
            sourceBadge = "Verified Luau",
            previewColorHex = 0xFF5EE8B7L,
            scriptName = "SafeDataStore",
            scriptType = ScriptType.Script,
            luauCode = """-- Safe DataStore + Leaderstats (Crabby Marketplace)
local Players = game:GetService("Players")
local DataStoreService = game:GetService("DataStoreService")
local store = DataStoreService:GetDataStore("CrabbyStats_v1")

local function save(player: Player)
    local stats = player:FindFirstChild("leaderstats")
    if not stats then return end
    pcall(function()
        store:SetAsync("u_" .. player.UserId, {
            Coins = stats.Coins.Value,
            Level = stats.Level.Value
        })
    end)
end

Players.PlayerAdded:Connect(function(player)
    local stats = Instance.new("Folder")
    stats.Name = "leaderstats"
    stats.Parent = player

    local coins = Instance.new("IntValue")
    coins.Name = "Coins"
    coins.Parent = stats

    local level = Instance.new("IntValue")
    level.Name = "Level"
    level.Value = 1
    level.Parent = stats

    local ok, data = pcall(function()
        return store:GetAsync("u_" .. player.UserId)
    end)
    if ok and data then
        coins.Value = data.Coins or 0
        level.Value = data.Level or 1
    end
end)

Players.PlayerRemoving:Connect(save)
game:BindToClose(function()
    for _, p in ipairs(Players:GetPlayers()) do save(p) end
end)
"""
        ),
        MarketplaceAsset(
            id = "mk_glass_hud",
            title = "Glassmorphic HUD & Shop UI",
            creator = "PixelPlum",
            category = MarketplaceCategory.UI_TEMPLATES,
            rating = 4.9f,
            installs = 6210,
            description = "Clean dark-purple ScreenGui builder with rounded corners and smooth TweenService open/close transitions.",
            tags = listOf("UI", "TweenService", "HUD", "Shop"),
            sourceBadge = "Verified Luau",
            previewColorHex = 0xFFC06CFFL,
            scriptName = "GlassHudClient",
            scriptType = ScriptType.LocalScript,
            luauCode = """-- Glassmorphic HUD Builder (LocalScript)
local Players = game:GetService("Players")
local TweenService = game:GetService("TweenService")

local player = Players.LocalPlayer
local gui = Instance.new("ScreenGui")
gui.Name = "CrabbyGlassHUD"
gui.ResetOnSpawn = false
gui.Parent = player:WaitForChild("PlayerGui")

local bar = Instance.new("Frame")
bar.Size = UDim2.fromOffset(220, 48)
bar.Position = UDim2.new(0.5, -110, 0, 16)
bar.BackgroundColor3 = Color3.fromRGB(22, 16, 38)
bar.BackgroundTransparency = 0.15
bar.Parent = gui

local corner = Instance.new("UICorner")
corner.CornerRadius = UDim.new(0, 24)
corner.Parent = bar

local label = Instance.new("TextLabel")
label.Size = UDim2.fromScale(1, 1)
label.BackgroundTransparency = 1
label.Font = Enum.Font.GothamBold
label.TextSize = 16
label.TextColor3 = Color3.fromRGB(235, 224, 255)
label.Text = "Crabby Experience"
label.Parent = bar
"""
        ),
        MarketplaceAsset(
            id = "mk_bounce_pad",
            title = "Jump Boost & Bounce Pad",
            creator = "VelocityWorks",
            category = MarketplaceCategory.GAME_TEMPLATES,
            rating = 4.7f,
            installs = 3890,
            description = "Adds a glowing bounce pad part plus a Luau impulse script for obbies and arena maps.",
            tags = listOf("Obby", "Physics", "JumpPad"),
            sourceBadge = "Crabby Official",
            previewColorHex = 0xFFFF7AA2L,
            scriptName = "BouncePadController",
            scriptType = ScriptType.Script,
            luauCode = """-- Bounce Pad Impulse Script
local pad = workspace:WaitForChild("BouncePad")
local BOOST_Y = 95

pad.Touched:Connect(function(hit)
    local root = hit.Parent and hit.Parent:FindFirstChild("HumanoidRootPart")
    if root and root:IsA("BasePart") then
        root.AssemblyLinearVelocity = Vector3.new(root.AssemblyLinearVelocity.X, BOOST_Y, root.AssemblyLinearVelocity.Z)
    end
end)
""",
            prefabObjects = listOf(
                SceneObject(name = "BouncePad", className = SceneClassName.CylinderPart, position = Vec3(0f, 0.5f, -3f), size = Vec3(5f, 0.8f, 5f), colorHex = 0xFFFF7AA2L, material = PartMaterial.Neon)
            )
        ),
        MarketplaceAsset(
            id = "mk_watchtower",
            title = "Modular Watchtower Kit",
            creator = "VoxelCraft",
            category = MarketplaceCategory.BUILDING,
            rating = 4.6f,
            installs = 2740,
            description = "Multi-part elevated outpost tower with platform floor, corner stilts, and ramp access.",
            tags = listOf("Building", "Tower", "Map"),
            sourceBadge = "Community Verified",
            previewColorHex = 0xFFFFC266L,
            prefabObjects = listOf(
                SceneObject(name = "Tower_Deck", className = SceneClassName.Part, position = Vec3(8f, 6f, -8f), size = Vec3(8f, 1f, 8f), colorHex = 0xFF4A3D6EL, material = PartMaterial.Wood),
                SceneObject(name = "Tower_Leg1", className = SceneClassName.Part, position = Vec3(5f, 3f, -5f), size = Vec3(1f, 6f, 1f), colorHex = 0xFF332B4CL, material = PartMaterial.Metal),
                SceneObject(name = "Tower_Leg2", className = SceneClassName.Part, position = Vec3(11f, 3f, -5f), size = Vec3(1f, 6f, 1f), colorHex = 0xFF332B4CL, material = PartMaterial.Metal),
                SceneObject(name = "Tower_Leg3", className = SceneClassName.Part, position = Vec3(5f, 3f, -11f), size = Vec3(1f, 6f, 1f), colorHex = 0xFF332B4CL, material = PartMaterial.Metal),
                SceneObject(name = "Tower_Leg4", className = SceneClassName.Part, position = Vec3(11f, 3f, -11f), size = Vec3(1f, 6f, 1f), colorHex = 0xFF332B4CL, material = PartMaterial.Metal),
                SceneObject(name = "Tower_Ramp", className = SceneClassName.WedgePart, position = Vec3(2f, 3f, -8f), size = Vec3(4f, 6f, 3f), colorHex = 0xFF7B57C9L, material = PartMaterial.SmoothPlastic)
            )
        ),
        MarketplaceAsset(
            id = "mk_day_night",
            title = "Smooth Day/Night Cycle",
            creator = "SkylineDev",
            category = MarketplaceCategory.COMMUNITY,
            rating = 4.9f,
            installs = 7330,
            description = "Lightweight server loop smoothly advancing Lighting.ClockTime with customizable day length.",
            tags = listOf("Lighting", "Atmosphere", "Cycle"),
            sourceBadge = "Community Verified",
            previewColorHex = 0xFF7B8BFFL,
            scriptName = "DayNightCycle",
            scriptType = ScriptType.Script,
            luauCode = """-- Smooth Day/Night Cycle
local Lighting = game:GetService("Lighting")
local MINUTES_PER_STEP = 1.5

task.spawn(function()
    while true do
        Lighting:SetMinutesAfterMidnight(Lighting:GetMinutesAfterMidnight() + MINUTES_PER_STEP)
        task.wait(0.2)
    end
end)
"""
        )
    )

    val lessons: List<Lesson> = listOf(
        Lesson(
            id = "les_luau_basics",
            title = "Luau Variables, Types & Functions",
            category = "Luau Basics",
            difficulty = "Beginner",
            durationMinutes = 6,
            summary = "Master local variables, optional type annotations, and clean functions in modern Roblox Luau.",
            sections = listOf(
                LessonSection(
                    heading = "Always Use local",
                    body = "In Luau, declaring variables with `local` keeps them scoped and significantly faster than globals. You can also add type annotations like `: number` or `: string` to catch mistakes early.",
                    codeSnippet = "local playerName: string = \"Crabby\"\nlocal coins: number = 250\nlocal isReady: boolean = true"
                ),
                LessonSection(
                    heading = "Writing Reusable Functions",
                    body = "Group repeated game logic into functions that take typed inputs and return a clear result.",
                    codeSnippet = "local function addReward(current: number, bonus: number): number\n    return current + bonus\nend\n\nprint(addReward(coins, 50))"
                )
            ),
            starterCode = """-- Lesson 1: Luau Basics
local playerName: string = "Crabby"
local score: number = 100

local function awardPoints(points: number)
    score += points
    print(playerName .. " now has " .. score .. " points!")
end

awardPoints(50)
""",
            quizQuestion = "Why should you prefer `local` variables in Luau?",
            quizOptions = listOf(
                "They are faster and prevent accidental global conflicts",
                "They automatically save to DataStoreService",
                "Global variables are not allowed in Roblox"
            ),
            quizCorrectIndex = 0
        ),
        Lesson(
            id = "les_events",
            title = "Events, Touched & Debounce",
            category = "Luau Basics",
            difficulty = "Beginner",
            durationMinutes = 8,
            summary = "Respond to player collisions safely without firing dozens of times per second.",
            sections = listOf(
                LessonSection(
                    heading = "Connecting to Events",
                    body = "Roblox objects fire events like `Part.Touched` or `Players.PlayerAdded`. Use `:Connect(function(...) end)` to listen.",
                    codeSnippet = "part.Touched:Connect(function(hit)\n    print(hit.Name .. \" touched the part!\")\nend)"
                ),
                LessonSection(
                    heading = "Preventing Spam with Debounce",
                    body = "A simple boolean flag plus `task.wait()` prevents a single step from awarding 20 coins at once.",
                    codeSnippet = "local debounce = false\npart.Touched:Connect(function()\n    if debounce then return end\n    debounce = true\n    task.wait(1)\n    debounce = false\nend)"
                )
            ),
            starterCode = """-- Lesson 2: Touched Event with Debounce
local part = workspace:WaitForChild("CenterBlock")
local debounce = false

part.Touched:Connect(function(hit)
    if debounce then return end
    debounce = true
    print("Touched by: " .. hit.Name)
    task.wait(1)
    debounce = false
end)
""",
            quizQuestion = "What is the purpose of a debounce variable in a Touched event?",
            quizOptions = listOf(
                "To make the part bounce physically",
                "To stop the event callback from firing repeatedly in rapid succession",
                "To delete the part after touching"
            ),
            quizCorrectIndex = 1
        ),
        Lesson(
            id = "les_cframe",
            title = "3D Building, Vector3 & CFrame",
            category = "3D Building",
            difficulty = "Intermediate",
            durationMinutes = 9,
            summary = "Position, rotate, and smoothly orient 3D Parts in Workspace using Vector3 and CFrame.",
            sections = listOf(
                LessonSection(
                    heading = "Vector3 vs CFrame",
                    body = "`Vector3.new(x, y, z)` stores position or size, while `CFrame` stores BOTH 3D position and 3D rotation together.",
                    codeSnippet = "part.Size = Vector3.new(6, 2, 6)\npart.CFrame = CFrame.new(0, 5, -10) * CFrame.Angles(0, math.rad(45), 0)"
                ),
                LessonSection(
                    heading = "Anchored & CanCollide",
                    body = "Set `Anchored = true` for static architecture, platforms, and obby pads so gravity doesn't pull them down."
                )
            ),
            starterCode = """-- Lesson 3: Spawning a Rotating Neon Part
local part = Instance.new("Part")
part.Name = "FloatingCrystal"
part.Size = Vector3.new(3, 3, 3)
part.Anchored = true
part.Material = Enum.Material.Neon
part.Color = Color3.fromRGB(155, 107, 255)
part.CFrame = CFrame.new(0, 6, -5)
part.Parent = workspace

task.spawn(function()
    while part.Parent do
        part.CFrame *= CFrame.Angles(0, math.rad(3), 0)
        task.wait(0.03)
    end
end)
""",
            quizQuestion = "What does CFrame store that Vector3 does not?",
            quizOptions = listOf(
                "Part color and material",
                "Both 3D position and 3D orientation/rotation",
                "Player leaderboard score"
            ),
            quizCorrectIndex = 1
        ),
        Lesson(
            id = "les_ui_tween",
            title = "Modern Roblox UI & TweenService",
            category = "UI Design",
            difficulty = "Intermediate",
            durationMinutes = 10,
            summary = "Build responsive mobile-friendly ScreenGuis with Scale sizing, UICorner, and smooth animations.",
            sections = listOf(
                LessonSection(
                    heading = "Use Scale for Mobile Screens",
                    body = "`UDim2.new(scaleX, offsetX, scaleY, offsetY)` lets UI adapt across phones, tablets, and desktops seamlessly.",
                    codeSnippet = "frame.AnchorPoint = Vector2.new(0.5, 0.5)\nframe.Position = UDim2.fromScale(0.5, 0.5)"
                ),
                LessonSection(
                    heading = "Animating with TweenService",
                    body = "Instead of teleporting panels, interpolate properties smoothly with `TweenInfo.new(0.3, Enum.EasingStyle.Quint)`."
                )
            ),
            starterCode = """-- Lesson 4: Smooth Tweened Banner
local TweenService = game:GetService("TweenService")
local Players = game:GetService("Players")

local gui = Instance.new("ScreenGui")
gui.Parent = Players.LocalPlayer:WaitForChild("PlayerGui")

local card = Instance.new("Frame")
card.AnchorPoint = Vector2.new(0.5, 0.5)
card.Position = UDim2.fromScale(0.5, 1.2)
card.Size = UDim2.fromScale(0.5, 0.25)
card.BackgroundColor3 = Color3.fromRGB(28, 20, 48)
card.Parent = gui

Instance.new("UICorner", card).CornerRadius = UDim.new(0, 18)

TweenService:Create(
    card,
    TweenInfo.new(0.45, Enum.EasingStyle.Back, Enum.EasingDirection.Out),
    { Position = UDim2.fromScale(0.5, 0.5) }
):Play()
""",
            quizQuestion = "Which service smoothly animates UI positions, sizes, and transparencies?",
            quizOptions = listOf(
                "CollectionService",
                "TweenService",
                "PathfindingService"
            ),
            quizCorrectIndex = 1
        ),
        Lesson(
            id = "les_remotes",
            title = "Client-Server RemoteEvents",
            category = "Game Systems",
            difficulty = "Advanced",
            durationMinutes = 11,
            summary = "Communicate securely between LocalScripts and Server Scripts while validating player requests.",
            sections = listOf(
                LessonSection(
                    heading = "Never Trust the Client",
                    body = "LocalScripts handle input and UI, while Server Scripts verify purchases, damage, and rewards. Put `RemoteEvent` instances in `ReplicatedStorage`.",
                    codeSnippet = "-- Client\nremote:FireServer(\"BuySword\")\n\n-- Server\nremote.OnServerEvent:Connect(function(player, itemId)\n    -- Verify coins on the server!\nend)"
                )
            ),
            starterCode = """-- Lesson 5: Secure RemoteEvent Server Handler
local ReplicatedStorage = game:GetService("ReplicatedStorage")

local buyRemote = Instance.new("RemoteEvent")
buyRemote.Name = "PurchaseItem"
buyRemote.Parent = ReplicatedStorage

local PRICES = { SpeedCoil = 100, GravityCoil = 250 }

buyRemote.OnServerEvent:Connect(function(player, itemName: string)
    local price = PRICES[itemName]
    if not price then return end
    print(player.Name .. " requested " .. itemName .. " for " .. price)
end)
""",
            quizQuestion = "Where should RemoteEvents be placed so both client and server can access them?",
            quizOptions = listOf(
                "ServerScriptService",
                "ReplicatedStorage",
                "ServerStorage"
            ),
            quizCorrectIndex = 1
        )
    )
}
