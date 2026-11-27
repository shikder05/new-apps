package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.example.ui.AmarHisabApp
import com.example.ui.viewmodel.AmarHisabViewModel

class MainActivity : FragmentActivity() {

    private val viewModel: AmarHisabViewModel by viewModels {
        val app = application as AmarHisabApplication
        AmarHisabViewModel.Factory(app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AmarHisabApp(viewModel = viewModel)
        }
    }
}
