package com.crabby.studio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.CrabbyUiState
import com.crabby.studio.CrabbyViewModel
import com.crabby.studio.data.catalog.CrabbyCatalog
import com.crabby.studio.data.model.Lesson
import com.crabby.studio.ui.components.CrabbyGlassCard
import com.crabby.studio.ui.components.CrabbyMascot
import com.crabby.studio.ui.components.CrabbyMood
import com.crabby.studio.ui.components.CrabbyPrimaryPill
import com.crabby.studio.ui.theme.LocalCrabbyPalette

@Composable
fun LearnScreen(
    state: CrabbyUiState,
    viewModel: CrabbyViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    var activeLesson by remember { mutableStateOf<Lesson?>(null) }

    if (activeLesson != null) {
        LessonDetailView(
            lesson = activeLesson!!,
            isCompleted = activeLesson!!.id in state.completedLessons,
            onBack = { activeLesson = null },
            onTryInStudio = {
                viewModel.insertCodeIntoStudio(activeLesson!!.starterCode, activeLesson!!.id)
                activeLesson = null
            },
            onComplete = { viewModel.markLessonCompleted(activeLesson!!.id) },
            modifier = modifier
        )
        return
    }

    val lessons = CrabbyCatalog.lessons
    val progress = if (lessons.isEmpty()) 0f else state.completedLessons.size.toFloat() / lessons.size.toFloat()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Learning Center", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                Text("Interactive Luau, 3D building & Roblox UI lessons", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            }
        }

        item {
            CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CrabbyMascot(
                        size = 58.dp,
                        mood = if (progress >= 1f) CrabbyMood.CELEBRATING else CrabbyMood.HAPPY
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Your Progress", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("${state.completedLessons.size} of ${lessons.size} lessons mastered", color = palette.textSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = palette.accentPrimary,
                            trackColor = palette.bgDeep,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        items(lessons, key = { it.id }) { lesson ->
            val done = lesson.id in state.completedLessons
            CrabbyGlassCard(
                onClick = { activeLesson = lesson },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(8.dp), color = palette.accentPrimary.copy(alpha = 0.2f)) {
                                Text(lesson.category, color = palette.accentSoft, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                            Text("${lesson.difficulty} • ${lesson.durationMinutes} min", color = palette.textMuted, fontSize = 11.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(lesson.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text(lesson.summary, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        if (done) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (done) palette.mintSuccess else palette.accentSoft,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LessonDetailView(
    lesson: Lesson,
    isCompleted: Boolean,
    onBack: () -> Unit,
    onTryInStudio: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    var selectedOption by remember(lesson.id) { mutableIntStateOf(-1) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Column {
                Text(lesson.title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Text("${lesson.category} • ${lesson.difficulty}", color = palette.accentSoft, fontSize = 12.sp)
            }
        }

        lesson.sections.forEach { sec ->
            CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(sec.heading, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text(sec.body, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                if (sec.codeSnippet != null) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0D0A17))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = sec.codeSnippet,
                            color = palette.accentSoft,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        CrabbyPrimaryPill(
            text = "Open Starter Code in Studio",
            icon = Icons.Rounded.Code,
            onClick = onTryInStudio,
            modifier = Modifier.fillMaxWidth()
        )

        // Interactive Quick Check Quiz
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Quick Check", style = MaterialTheme.typography.titleMedium, color = palette.accentSoft)
            Spacer(Modifier.height(6.dp))
            Text(lesson.quizQuestion, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
            Spacer(Modifier.height(10.dp))

            lesson.quizOptions.forEachIndexed { idx, opt ->
                val picked = selectedOption == idx
                val correct = idx == lesson.quizCorrectIndex
                val borderCol = when {
                    picked && correct -> palette.mintSuccess
                    picked && !correct -> palette.coralHighlight
                    else -> palette.borderSubtle
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (picked) borderCol.copy(alpha = 0.2f) else palette.bgElevated,
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clickable {
                            selectedOption = idx
                            if (correct && !isCompleted) onComplete()
                        }
                ) {
                    Text(opt, color = palette.textPrimary, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            if (selectedOption == lesson.quizCorrectIndex || isCompleted) {
                Spacer(Modifier.height(8.dp))
                Text("Correct! Lesson marked complete 🦀", color = palette.mintSuccess, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            } else if (selectedOption != -1) {
                Spacer(Modifier.height(8.dp))
                Text("Not quite — try another answer!", color = palette.coralHighlight, fontSize = 12.sp)
            }
        }
    }
}
