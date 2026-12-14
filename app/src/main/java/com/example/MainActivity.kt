package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.ProjectsHomeScreen
import com.example.ui.screens.StudioWorkspaceScreen
import com.example.ui.theme.ArchiStudioTheme
import com.example.viewmodel.StudioViewModel
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
data class StudioRoute(val projectId: String)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(
        android.graphics.Color.TRANSPARENT,
        android.graphics.Color.TRANSPARENT,
      ),
      navigationBarStyle = SystemBarStyle.light(
        android.graphics.Color.TRANSPARENT,
        android.graphics.Color.TRANSPARENT,
      ),
    )
    setContent {
      ArchiStudioTheme {
        val navController = rememberNavController()
        val studioViewModel: StudioViewModel = viewModel()
        val savedProjects by studioViewModel.savedProjects.collectAsStateWithLifecycle()
        val uiState by studioViewModel.uiState.collectAsStateWithLifecycle()

        NavHost(
          navController = navController,
          startDestination = HomeRoute,
        ) {
          composable<HomeRoute> {
            ProjectsHomeScreen(
              savedProjects = savedProjects,
              onCreateBlank = {
                studioViewModel.createBlankProject { id ->
                  navController.navigate(StudioRoute(id))
                }
              },
              onSelectTemplate = { tpl ->
                studioViewModel.createFromTemplate(tpl) { id ->
                  navController.navigate(StudioRoute(id))
                }
              },
              onOpenProject = { proj ->
                studioViewModel.openProject(proj) { id ->
                  navController.navigate(StudioRoute(id))
                }
              },
              onDuplicateProject = studioViewModel::duplicateProject,
              onRenameProject = studioViewModel::renameProject,
              onDeleteProject = studioViewModel::deleteProject,
            )
          }
          composable<StudioRoute> {
            StudioWorkspaceScreen(
              uiState = uiState,
              viewModel = studioViewModel,
              onNavigateBack = { navController.popBackStack() },
            )
          }
        }
      }
    }
  }
}
