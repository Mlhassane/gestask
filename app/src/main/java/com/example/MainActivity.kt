package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.TaskDatabase
import com.example.data.TaskRepository
import com.example.ui.TaskAppScreen
import com.example.ui.TaskViewModel
import com.example.ui.TaskViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Core data dependencies
        val database = TaskDatabase.getDatabase(this)
        val repository = TaskRepository(database.taskDao())

        setContent {
            MyApplicationTheme(dynamicColor = false) { // Keep our beautiful custom style constant
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val taskViewModel: TaskViewModel = viewModel(
                        factory = TaskViewModelFactory(
                            application = application,
                            repository = repository
                        )
                    )
                    TaskAppScreen(viewModel = taskViewModel)
                }
            }
        }
    }
}
