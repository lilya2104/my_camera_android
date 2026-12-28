package com.example.mycamera

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.video.VideoFrameDecoder
import com.example.mycamera.ui.fragments.GalleryElementFragment
import com.example.mycamera.ui.fragments.GalleryFragment
import com.example.mycamera.ui.fragments.PhotoFragment
import com.example.mycamera.ui.fragments.VideoFragment
import com.example.mycamera.ui.theme.MyCameraTheme


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SingletonImageLoader.setSafe { context ->
            ImageLoader.Builder(context)
                .components { add(VideoFrameDecoder.Factory()) }
                .build()
        }
        setContent {
            val navController = rememberNavController()
            MyCameraTheme {
                NavHost(
                    navController = navController,
                    startDestination = MainActivityRoutes.Photo
                ) {
                    composable<MainActivityRoutes.Photo> {
                        PhotoFragment(
                            onVideoClick = { navController.navigate(MainActivityRoutes.Video) },
                            onGalleryClick = { navController.navigate(MainActivityRoutes.Gallery) }
                        )
                    }
                    composable<MainActivityRoutes.Video> {
                        VideoFragment(
                            onPhotoClick = { navController.navigate(MainActivityRoutes.Photo) },
                            onGalleryClick = { navController.navigate(MainActivityRoutes.Gallery) }
                        )
                    }
                    composable<MainActivityRoutes.Gallery> {
                        GalleryFragment(
                            onElementClick = { uri ->
                                navController.navigate(MainActivityRoutes.GalleryElement(uri))
                            },
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable<MainActivityRoutes.GalleryElement> { backStackEntry ->
                        val route = backStackEntry.toRoute<MainActivityRoutes.GalleryElement>()

                        GalleryElementFragment(
                            uri = route.uri,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}