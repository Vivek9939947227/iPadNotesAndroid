package com.ipadnotes.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ipadnotes.app.ui.screens.MainNotesScreen
import com.ipadnotes.app.ui.theme.IPadNotesTheme
import com.ipadnotes.app.viewmodel.NotesViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IPadNotesTheme {
                val vm: NotesViewModel = viewModel()
                MainNotesScreen(viewModel = vm)
            }
        }
    }
}
