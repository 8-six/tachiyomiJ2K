@file:Suppress("ALL")

package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
internal enum class Fmt(val label: String, val icon: String) { COMFY("Confortável", "covers_titled"), COMPACT("Compacta", "covers_compact"), ROW("Fileira", "view_row"), LIST("Lista", "view_list") }
internal data class Look(val fmt: Fmt = Fmt.COMPACT, val cols: Int = 3, val title: Boolean = true, val author: Boolean = false, val outline: Boolean = true, val unread: Int = 2, val down: Boolean = false, val lang: Boolean = false, val source: Boolean = false)
