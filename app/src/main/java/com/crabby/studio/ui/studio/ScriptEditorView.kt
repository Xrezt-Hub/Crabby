package com.crabby.studio.ui.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.data.model.AppSettings
import com.crabby.studio.data.model.ScriptFile
import com.crabby.studio.data.model.ScriptType
import com.crabby.studio.ui.theme.LocalCrabbyPalette

data class LuauDiagnostic(val line: Int, val message: String, val isWarning: Boolean = false)

private val LUAU_KEYWORDS = setOf(
    "local", "function", "end", "if", "then", "else", "elseif", "for", "in", "do",
    "while", "repeat", "until", "return", "break", "continue", "and", "or", "not",
    "true", "false", "nil", "type", "export"
)

private val ROBLOX_GLOBALS = setOf(
    "game", "workspace", "script", "Instance", "Vector3", "Vector2", "CFrame",
    "Color3", "UDim2", "UDim", "Enum", "task", "math", "string", "table",
    "print", "warn", "error", "pcall", "xpcall", "ipairs", "pairs", "typeof",
    "Players", "TweenService", "RunService", "UserInputService", "ReplicatedStorage",
    "DataStoreService", "CollectionService", "Lighting", "TweenInfo"
)

private val AUTOCOMPLETE_WORDS = (LUAU_KEYWORDS + ROBLOX_GLOBALS + setOf(
    "GetService", "WaitForChild", "FindFirstChild", "FindFirstChildOfClass",
    "Connect", "FireServer", "OnServerEvent", "PlayerAdded", "CharacterAdded",
    "Touched", "Heartbeat", "fromRGB", "fromOffset", "fromScale", "new"
)).sorted()

@Composable
fun ScriptEditorView(
    scripts: List<ScriptFile>,
    openScriptIds: List<String>,
    activeScriptId: String?,
    settings: AppSettings,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCreateScript: (String, ScriptType) -> Unit,
    onUpdateContent: (String, String) -> Unit,
    onAskCrabby: (ScriptFile) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    val clipboard = LocalClipboardManager.current

    val activeScript = scripts.firstOrNull { it.id == activeScriptId } ?: scripts.firstOrNull()
    var showNewDialog by remember { mutableStateOf(false) }
    var showFindReplace by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }

    var editorValue by remember(activeScript?.id) {
        mutableStateOf(TextFieldValue(activeScript?.content ?: ""))
    }
    val undoStack = remember(activeScript?.id) { mutableStateListOf<String>() }
    val redoStack = remember(activeScript?.id) { mutableStateListOf<String>() }

    LaunchedEffect(activeScript?.content) {
        if (activeScript != null && activeScript.content != editorValue.text) {
            editorValue = TextFieldValue(activeScript.content, TextRange(activeScript.content.length))
        }
    }

    val diagnostics = remember(editorValue.text) { lintLuau(editorValue.text) }
    val currentWord = remember(editorValue) { extractCurrentWord(editorValue) }
    val suggestions = remember(currentWord, settings.editorAutoComplete) {
        if (!settings.editorAutoComplete || currentWord.length < 2) emptyList()
        else AUTOCOMPLETE_WORDS.filter { it.startsWith(currentWord, ignoreCase = true) && it != currentWord }.take(6)
    }

    fun applyTextChange(nextValue: TextFieldValue, recordUndo: Boolean = true) {
        if (recordUndo && editorValue.text != nextValue.text) {
            undoStack.add(editorValue.text)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
        editorValue = nextValue
        if (activeScript != null) {
            onUpdateContent(activeScript.id, nextValue.text)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Script Tabs Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val tabScripts = if (openScriptIds.isNotEmpty()) {
                openScriptIds.mapNotNull { id -> scripts.firstOrNull { it.id == id } }
            } else scripts

            tabScripts.forEach { script ->
                val isSelected = script.id == activeScript?.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) palette.accentPrimary.copy(alpha = 0.24f) else palette.surfaceGlass,
                    border = BorderStroke(1.dp, if (isSelected) palette.accentPrimary else palette.borderSubtle),
                    modifier = Modifier.clickable { onSelectTab(script.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${script.name}.lua",
                            color = if (isSelected) palette.textPrimary else palette.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (tabScripts.size > 1) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Close tab",
                                tint = palette.textMuted,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onCloseTab(script.id) }
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.accentPrimary.copy(alpha = 0.16f),
                modifier = Modifier.clickable { showNewDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "New script", tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("New", color = palette.accentSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Editor Action Toolbar (Undo, Redo, Find, Copy, Paste, Diagnostics, Ask Crabby)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surfaceGlass)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            redoStack.add(editorValue.text)
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            applyTextChange(TextFieldValue(prev, TextRange(prev.length)), recordUndo = false)
                        }
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Undo, contentDescription = "Undo", tint = if (undoStack.isNotEmpty()) palette.textPrimary else palette.textMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            undoStack.add(editorValue.text)
                            val next = redoStack.removeAt(redoStack.lastIndex)
                            applyTextChange(TextFieldValue(next, TextRange(next.length)), recordUndo = false)
                        }
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Redo, contentDescription = "Redo", tint = if (redoStack.isNotEmpty()) palette.textPrimary else palette.textMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { showFindReplace = !showFindReplace }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = "Find and Replace", tint = if (showFindReplace) palette.accentSoft else palette.textSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { clipboard.setText(AnnotatedString(editorValue.text)) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                }
                IconButton(
                    onClick = {
                        val pasted = clipboard.getText()?.text ?: return@IconButton
                        val cur = editorValue
                        val s = cur.selection.min
                        val e = cur.selection.max
                        val merged = cur.text.replaceRange(s, e, pasted)
                        applyTextChange(TextFieldValue(merged, TextRange(s + pasted.length)))
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste", tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (diagnostics.isEmpty()) palette.mintSuccess.copy(alpha = 0.16f) else palette.coralHighlight.copy(alpha = 0.2f),
                    modifier = Modifier.clickable { showDiagnostics = !showDiagnostics }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = "Diagnostics",
                            tint = if (diagnostics.isEmpty()) palette.mintSuccess else palette.coralHighlight,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (diagnostics.isEmpty()) "OK" else "${diagnostics.size}",
                            color = if (diagnostics.isEmpty()) palette.mintSuccess else palette.coralHighlight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (activeScript != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accentPrimary.copy(alpha = 0.24f),
                        modifier = Modifier.clickable { onAskCrabby(activeScript) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Ask Crabby", tint = palette.accentSoft, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("AI", color = palette.accentSoft, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Find & Replace Bar
        if (showFindReplace) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.bgElevated)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = findQuery,
                    onValueChange = { findQuery = it },
                    placeholder = { Text("Find", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = replaceQuery,
                    onValueChange = { replaceQuery = it },
                    placeholder = { Text("Replace", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    if (findQuery.isNotEmpty()) {
                        val replaced = editorValue.text.replace(findQuery, replaceQuery)
                        applyTextChange(TextFieldValue(replaced, TextRange(replaced.length)))
                    }
                }) {
                    Text("All", color = palette.accentSoft, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Diagnostics Drawer
        if (showDiagnostics && diagnostics.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.coralHighlight.copy(alpha = 0.12f))
                    .border(1.dp, palette.coralHighlight.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                diagnostics.take(4).forEach { diag ->
                    Text(
                        text = "Line ${diag.line}: ${diag.message}",
                        color = if (diag.isWarning) palette.amberWarn else palette.coralHighlight,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Live Autocomplete Bar
        if (suggestions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestions.forEach { word ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accentPrimary.copy(alpha = 0.22f),
                        modifier = Modifier.clickable {
                            val cursor = editorValue.selection.start
                            val replaceStart = (cursor - currentWord.length).coerceAtLeast(0)
                            val updated = editorValue.text.replaceRange(replaceStart, cursor, word)
                            applyTextChange(TextFieldValue(updated, TextRange(replaceStart + word.length)))
                        }
                    ) {
                        Text(
                            text = word,
                            color = palette.accentSoft,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Main Code Editor Surface with Synced Line Numbers
        val vScroll = rememberScrollState()
        val hScroll = rememberScrollState()
        val lineCount = maxOf(1, editorValue.text.count { it == '\n' } + 1)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0D0A17))
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(vScroll)
                    .padding(vertical = 10.dp)
            ) {
                if (settings.editorLineNumbers) {
                    Column(
                        modifier = Modifier
                            .padding(start = 10.dp, end = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        for (line in 1..lineCount) {
                            Text(
                                text = "$line",
                                color = palette.textMuted,
                                fontSize = settings.editorFontSizeSp.sp,
                                lineHeight = (settings.editorFontSizeSp + 6).sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                BasicTextField(
                    value = editorValue,
                    onValueChange = { incoming ->
                        val processed = if (settings.editorAutoIndent && incoming.text.length == editorValue.text.length + 1) {
                            val idx = incoming.selection.start - 1
                            if (idx >= 0 && incoming.text.getOrNull(idx) == '\n') {
                                val prevLineStart = incoming.text.lastIndexOf('\n', idx - 1) + 1
                                val prevLine = incoming.text.substring(prevLineStart, idx)
                                val leadingSpaces = prevLine.takeWhile { it == ' ' }
                                val extraIndent = if (prevLine.trimEnd().endsWith("then") ||
                                    prevLine.trimEnd().endsWith("do") ||
                                    prevLine.trimEnd().contains("function(") ||
                                    prevLine.trimEnd().endsWith(")")
                                ) " ".repeat(settings.editorTabSize) else ""
                                val indent = leadingSpaces + extraIndent
                                val withIndent = incoming.text.substring(0, idx + 1) + indent + incoming.text.substring(idx + 1)
                                TextFieldValue(withIndent, TextRange(idx + 1 + indent.length))
                            } else incoming
                        } else incoming
                        applyTextChange(processed)
                    },
                    textStyle = TextStyle(
                        color = palette.textPrimary,
                        fontSize = settings.editorFontSizeSp.sp,
                        lineHeight = (settings.editorFontSizeSp + 6).sp,
                        fontFamily = FontFamily.Monospace
                    ),
                    cursorBrush = SolidColor(palette.accentPrimary),
                    visualTransformation = remember { LuauSyntaxVisualTransformation() },
                    modifier = Modifier
                        .weight(1f)
                        .let { if (!settings.editorWordWrap) it.horizontalScroll(hScroll) else it }
                        .padding(end = 12.dp)
                )
            }
        }

        // Mobile Quick-Key Accessory Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val keys = listOf("    " to "Tab", "local " to "local", "function " to "func", "end" to "end", "()" to "()", "{}" to "{}", "-- " to "--", "\"\"" to "\"\"", " = " to "=")
            keys.forEach { (insert, label) ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surfaceGlassStrong,
                    modifier = Modifier.clickable {
                        val s = editorValue.selection.min
                        val e = editorValue.selection.max
                        val updated = editorValue.text.replaceRange(s, e, insert)
                        applyTextChange(TextFieldValue(updated, TextRange(s + insert.length)))
                    }
                ) {
                    Text(
                        text = label,
                        color = palette.accentSoft,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    if (showNewDialog) {
        var newName by remember { mutableStateOf("") }
        var selectedType by remember { mutableStateOf(ScriptType.Script) }
        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text("New Luau Script") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Script Name") },
                        placeholder = { Text("e.g. CoinHandler") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ScriptType.entries.forEach { type ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selectedType == type) palette.accentPrimary.copy(alpha = 0.25f) else palette.surfaceGlass,
                                modifier = Modifier.clickable { selectedType = type }
                            ) {
                                Text(
                                    text = type.label,
                                    color = if (selectedType == type) palette.accentSoft else palette.textSecondary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onCreateScript(newName, selectedType)
                    showNewDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private class LuauSyntaxVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val highlighted = buildAnnotatedString {
            append(raw)
            // Comments
            Regex("--[^\\n]*").findAll(raw).forEach {
                addStyle(SpanStyle(color = Color(0xFF776C94)), it.range.first, it.range.last + 1)
            }
            // Strings
            Regex("\"([^\"\\\\]|\\\\.)*\"|'([^'\\\\]|\\\\.)*'").findAll(raw).forEach {
                addStyle(SpanStyle(color = Color(0xFF7BE8B7)), it.range.first, it.range.last + 1)
            }
            // Numbers
            Regex("\\b\\d+(\\.\\d+)?\\b").findAll(raw).forEach {
                addStyle(SpanStyle(color = Color(0xFFFFC266)), it.range.first, it.range.last + 1)
            }
            // Words (keywords & Roblox globals)
            Regex("\\b[A-Za-z_][A-Za-z0-9_]*\\b").findAll(raw).forEach { match ->
                val word = match.value
                when {
                    word in LUAU_KEYWORDS -> addStyle(
                        SpanStyle(color = Color(0xFFC38CFF), fontWeight = FontWeight.SemiBold),
                        match.range.first,
                        match.range.last + 1
                    )
                    word in ROBLOX_GLOBALS -> addStyle(
                        SpanStyle(color = Color(0xFF7EC8FF)),
                        match.range.first,
                        match.range.last + 1
                    )
                }
            }
        }
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}

private fun extractCurrentWord(value: TextFieldValue): String {
    val cursor = value.selection.start.coerceIn(0, value.text.length)
    var i = cursor - 1
    while (i >= 0 && (value.text[i].isLetterOrDigit() || value.text[i] == '_')) {
        i--
    }
    return value.text.substring(i + 1, cursor)
}

private fun lintLuau(code: String): List<LuauDiagnostic> {
    val issues = mutableListOf<LuauDiagnostic>()
    var blockDepth = 0
    var parenDepth = 0
    val lines = code.lines()

    lines.forEachIndexed { idx, rawLine ->
        val lineNum = idx + 1
        val stripped = rawLine.substringBefore("--")
        val trimmed = stripped.trim()
        if (trimmed.isEmpty()) return@forEachIndexed

        if (Regex("\\bwait\\s*\\(").containsMatchIn(stripped) && !stripped.contains("task.wait")) {
            issues.add(LuauDiagnostic(lineNum, "Prefer task.wait() over deprecated wait()", isWarning = true))
        }
        if (Regex("\\bspawn\\s*\\(").containsMatchIn(stripped) && !stripped.contains("task.spawn")) {
            issues.add(LuauDiagnostic(lineNum, "Prefer task.spawn() over deprecated spawn()", isWarning = true))
        }

        val opens = Regex("\\b(function|if|for|while)\\b").findAll(stripped).count()
        val closes = Regex("\\bend\\b").findAll(stripped).count()
        blockDepth += opens - closes

        parenDepth += stripped.count { it == '(' } - stripped.count { it == ')' }
        if (stripped.count { it == '"' } % 2 != 0) {
            issues.add(LuauDiagnostic(lineNum, "Unclosed string literal '\"'"))
        }
    }

    if (blockDepth > 0) {
        issues.add(LuauDiagnostic(lines.size.coerceAtLeast(1), "Missing $blockDepth 'end' keyword(s)"))
    } else if (blockDepth < 0) {
        issues.add(LuauDiagnostic(lines.size.coerceAtLeast(1), "Unexpected extra 'end' keyword"))
    }
    if (parenDepth != 0) {
        issues.add(LuauDiagnostic(lines.size.coerceAtLeast(1), "Unbalanced parentheses '(' / ')'"))
    }
    return issues
}
