package com.moly3.cedarjam.pages.page_collection.ui.internal

import androidx.compose.runtime.Composable
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.done
import com.moly3.cedarjam.ui.filter_all
import com.moly3.cedarjam.ui.filter_todo
import org.jetbrains.compose.resources.stringResource

/** Row completion filter for a collection (E4.x "фильтровать"). */
enum class CompletionFilter {
    All,
    Completed,
    Todo;

    /** SQL value: 1 = completed, 0 = not completed, null = no filter. */
    fun toCompletedLong(): Long? = when (this) {
        All -> null
        Completed -> 1L
        Todo -> 0L
    }

    companion object {
        /** Inverse of [toCompletedLong] for restoring a saved view. */
        fun fromCompletedLong(value: Long?): CompletionFilter = when (value) {
            1L -> Completed
            0L -> Todo
            else -> All
        }
    }
}

/** Localised display label. Resolved at composition time so it follows the active locale. */
@Composable
fun CompletionFilter.label(): String = when (this) {
    CompletionFilter.All -> stringResource(Res.string.filter_all)
    CompletionFilter.Completed -> stringResource(Res.string.done)
    CompletionFilter.Todo -> stringResource(Res.string.filter_todo)
}
