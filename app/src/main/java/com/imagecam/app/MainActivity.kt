package com.imagecam.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.min

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ImageCamScreen() }
    }
}

@Composable
private fun ImageCamScreen() {
    val context = LocalContext.current
    var avatars by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var avatarNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var mode by remember { mutableStateOf("photo") }
    var discordMode by remember { mutableStateOf(false) }
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var cameraRequested by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        val loaded = uris.mapNotNull { uri ->
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
        if (loaded.isNotEmpty()) {
            avatars = loaded
            avatarNames = uris.mapIndexed { index, uri -> uri.lastPathSegment ?: "Image ${index + 1}" }
            mode = "photo"
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        cameraGranted = granted
        cameraRequested = true
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("IMAGE STUDIO", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    Text("ImageCam", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("Mode photo + avatar suivi par le visage", style = MaterialTheme.typography.bodyMedium)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (mode == "photo") {
                        Button(onClick = { mode = "vtuber" }) { Text("Mode VTuber") }
                    } else {
                        OutlinedButton(onClick = { mode = "photo" }) { Text("Mode photo") }
                    }
                    OutlinedButton(onClick = { picker.launch("image/*") }) { Text("Importer des images") }
                    OutlinedButton(onClick = { discordMode = !discordMode }) {
                        Text(if (discordMode) "Quitter mode Discord" else "Mode Discord")
                    }
                }

                if (discordMode) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Présentation pour Discord", fontWeight = FontWeight.Bold)
                            Text("1. Dans Discord, démarre un partage d’écran.")
                            Text("2. Reviens sur ImageCam et laisse l’avatar affiché.")
                            Text("3. Arrête le partage depuis la notification Android ou Discord.")
                            Text("Discord recevra l’écran partagé, pas une caméra virtuelle. Le mode photo est le plus fiable ; le suivi du visage peut s’interrompre selon le téléphone.")
                        }
                    }
                }

                if (avatars.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(avatars) { index, bitmap ->
                            Card(
                                modifier = Modifier.size(width = 76.dp, height = 88.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = avatarNames.getOrNull(index) ?: "Avatar ${index + 1}",
                                    modifier = Modifier.fillMaxSize().padding(4.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                    }
                    Text("${avatars.size} image(s) importée(s). La première sert d'avatar principal.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                            contentAlignment = Alignment.Center
                        ) { Text("Importe une ou plusieurs images PNG/JPG pour commencer.") }
                    }
                }

                if (mode == "photo") {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                        Box(
                            modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            val bitmap = avatars.firstOrNull()
                            if (bitmap != null) {
                                Image(bitmap.asImageBitmap(), "Avatar fixe", Modifier.fillMaxSize().padding(8.dp), contentScale = ContentScale.Fit)
                            } else Text("Aucun avatar sélectionné")
                        }
                    }
                    Text("Mode photo : ton image reste fixe dans l'aperçu.", style = MaterialTheme.typography.bodySmall)
                } else {
                    if (!cameraGranted) {
                        Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                            Text(if (cameraRequested) "Autoriser la caméra pour le suivi" else "Activer le suivi du visage")
                        }
                        Text("La caméra est utilisée uniquement dans ImageCam, pas dans Discord ou Chrome.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        FaceAvatarPreview(
                            avatar = avatars.firstOrNull(),
                            smileAvatar = avatars.getOrNull(1),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Le suivi utilise la caméra avant pour incliner l'avatar et détecter le sourire. Il fonctionne dans l'aperçu ImageCam uniquement.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Text(
                    "Import de modèles VTuber : cette première version accepte des images PNG/JPG (dont PNGtuber), pas encore les modèles Live2D/VRM riggés.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Important : ImageCam ne remplace pas encore la caméra système. Android ne fournit pas à une application ordinaire une caméra virtuelle universelle pour toutes les autres applis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FaceAvatarPreview(avatar: Bitmap?, smileAvatar: Bitmap?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var yaw by remember { mutableFloatStateOf(0f) }
    var roll by remember { mutableFloatStateOf(0f) }
    var smiling by remember { mutableStateOf(false) }

    val detector = remember {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .build()
        FaceDetection.getClient(options)
    }
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            detector.close()
            executor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier.aspectRatio(4f / 3f),
        factory = { viewContext ->
            PreviewView(viewContext).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                val cameraProviderFuture = ProcessCameraProvider.getInstance(viewContext)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = androidx.camera.core.Preview.Builder().build().also {
                        it.setSurfaceProvider(this.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(executor) { imageProxy ->
                        analyzeFace(imageProxy, detector) { face ->
                            if (face != null) {
                                yaw = (face.headEulerAngleY / 35f).coerceIn(-1f, 1f)
                                roll = face.headEulerAngleZ.coerceIn(-25f, 25f)
                                smiling = (face.smilingProbability ?: 0f) > 0.55f
                            }
                        }
                    }
                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_FRONT_CAMERA,
                            preview,
                            analysis
                        )
                    } catch (_: Exception) { }
                }, ContextCompat.getMainExecutor(viewContext))
            }
        }
    )

    Box(modifier = modifier.aspectRatio(4f / 3f), contentAlignment = Alignment.Center) {
        val chosen = if (smiling && smileAvatar != null) smileAvatar else avatar
        if (chosen != null) {
            Image(
                bitmap = chosen.asImageBitmap(),
                contentDescription = "Avatar suivi",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp)
                    .graphicsLayer {
                        rotationZ = roll
                        rotationY = yaw * 22f
                        scaleX = 1f - (kotlin.math.abs(yaw) * 0.06f)
                    },
                contentScale = ContentScale.Fit
            )
        } else {
            Text("Importe un avatar pour voir le suivi.")
        }
        Text(
            if (smiling) "Expression : sourire" else "Suivi du visage actif",
            modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun analyzeFace(
    imageProxy: ImageProxy,
    detector: com.google.mlkit.vision.face.FaceDetector,
    onFace: (Face?) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }
    val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    detector.process(input)
        .addOnSuccessListener { faces -> onFace(faces.firstOrNull()) }
        .addOnFailureListener { onFace(null) }
        .addOnCompleteListener { imageProxy.close() }
}
