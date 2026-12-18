package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.NustUniverseApp
import com.example.ui.theme.NustUniverseTheme
import com.example.ui.viewmodel.CampusViewModel
import com.example.ui.viewmodel.CommunityViewModel
import com.example.ui.viewmodel.ShuttlesViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NustUniverseTheme {
                val shuttlesViewModel: ShuttlesViewModel = viewModel()
                val campusViewModel: CampusViewModel = viewModel(
                    factory = CampusViewModel.factory(application)
                )
                val communityViewModel: CommunityViewModel = viewModel()
                NustUniverseApp(
                    shuttlesViewModel = shuttlesViewModel,
                    campusViewModel = campusViewModel,
                    communityViewModel = communityViewModel
                )
            }
        }
    }
}
