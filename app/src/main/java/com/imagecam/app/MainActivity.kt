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
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors

private val Night = Color(0xFF090A0D)
private val Panel = Color(0xFF14161B)
private val PanelRaised = Color(0xFF1C2027)
private val Accent = Color(0xFF9B8CFF)
private val Muted = Color(0xFF969BA8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CamTheme { CamHome() } }
    }
}

@Composable
private fun CamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            onPrimary = Color(0xFF100D20),
            background = Night,
            onBackground = Color(0xFFF4F3F8),
            surface = Panel,
            onSurface = Color(0xFFF4F3F8),
            surfaceVariant = PanelRaised,
            onSurfaceVariant = Muted,
            secondary = Color(0xFF7DDCC3)
        ),
        content = content
    )
}

@Composable
private fun CamHome() {
    val context = LocalContext.current
    var avatars by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var avatarNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedIndex by remember { mutableStateOf(0) }
    var faceMode by remember { mutableStateOf(false) }
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var status by remember { mutableStateOf("Prêt à importer tes visuels.") }
    var showInfo by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val loaded = mutableListOf<Bitmap>()
        val names = mutableListOf<String>()
        uris.forEachIndexed { index, uri ->
            runCatching {
                val bitmap = context.contentResolver.openInputStream(uri)?.use { input ->
                    val bytes = input.readBytes()
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    var sample = 1
                    while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                }
                bitmap
            }.getOrNull()?.let { bitmap ->
                loaded.add(bitmap)
                names.add(uri.lastPathSegment?.substringAfterLast('/') ?: "Visuel ${index + 1}")
            }
        }
        if (loaded.isNotEmpty()) {
            avatars = avatars + loaded
            avatarNames = avatarNames + names
            selectedIndex = avatars.size - loaded.size
            status = "${loaded.size} visuel(s) ajouté(s) à ta bibliothèque."
        } else {
            status = "Impossible de lire ces fichiers. Essaie des images PNG ou JPG."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        cameraGranted = granted
        status = if (granted) "Caméra autorisée pour le suivi dans Cam." else "Autorisation caméra refusée. Le mode image reste disponible."
    }

    Scaffold(
        containerColor = Night,
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth().background(Panel).padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomAction(Icons.Outlined.Image, "Studio", true)
                BottomAction(Icons.Outlined.Face, "Avatar", false)
                BottomAction(Icons.Outlined.Tune, "Réglages", false)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(Accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = Color(0xFF100D20), modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("CAM", fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("STUDIO CRÉATIF", color = Muted, fontSize = 10.sp, letterSpacing = 1.8.sp)
                }
                Surface(shape = CircleShape, color = Color(0xFF1A302A)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Color(0xFF7DDCC3), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("PRÊT", color = Color(0xFF7DDCC3), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Ton espace visuel", fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("Prépare tes images et ton avatar en quelques gestes.", color = Muted, fontSize = 13.sp)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Panel)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("APERÇU", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp, modifier = Modifier.weight(1f))
                        Text(if (faceMode) "SUIVI FACIAL" else "IMAGE FIXE", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF090B10)),
                        contentAlignment = Alignment.Center
                    ) {
                        val selected = avatars.getOrNull(selectedIndex)
                        if (faceMode && cameraGranted) {
                            FaceAvatarPreview(
                                avatar = selected,
                                smileAvatar = avatars.getOrNull(if (selectedIndex + 1 < avatars.size) selectedIndex + 1 else selectedIndex),
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (selected != null) {
                            Image(
                                bitmap = selected.asImageBitmap(),
                                contentDescription = "Aperçu du visuel sélectionné",
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = Muted, modifier = Modifier.size(38.dp))
                                Text("Ton prochain visuel commence ici", color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { picker.launch("image/*") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF100D20))
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("Importer", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                if (cameraGranted) {
                                    faceMode = !faceMode
                                } else {
                                    permissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Outlined.Face, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(if (faceMode) "Mode image" else "Suivi visage")
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Bibliothèque", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("${avatars.size} visuel(s) importé(s)", color = Muted, fontSize = 12.sp)
                }
                if (avatars.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            avatars = emptyList()
                            avatarNames = emptyList()
                            selectedIndex = 0
                            faceMode = false
                            status = "Bibliothèque vidée."
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Vider la bibliothèque", modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Vider")
                    }
                }
            }

            if (avatars.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = Accent, modifier = Modifier.size(25.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Aucun visuel pour le moment", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Importe des PNG ou JPG depuis ton appareil.", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    avatars.forEachIndexed { index, bitmap ->
                        Card(
                            onClick = { selectedIndex = index; faceMode = false },
                            modifier = Modifier.size(82.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = if (index == selectedIndex) Color(0xFF302B49) else PanelRaised)
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = avatarNames.getOrNull(index) ?: "Visuel ${index + 1}",
                                modifier = Modifier.fillMaxSize().padding(5.dp),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = Muted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(status, color = Muted, fontSize = 11.sp)
            }
            Text(
                "Le suivi facial et l’aperçu fonctionnent dans Cam. Le partage vers une autre application passe par les fonctions de partage d’écran Android.",
                color = Muted,
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun BottomAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = label, tint = if (selected) Accent else Muted, modifier = Modifier.size(20.dp))
        Text(label, color = if (selected) Color.White else Muted, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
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
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .build()
        )
    }
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            detector.close()
            executor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            PreviewView(viewContext).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                val providerFuture = ProcessCameraProvider.getInstance(viewContext)
                providerFuture.addListener({
                    runCatching {
                        val provider = providerFuture.get()
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(surfaceProvider) }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(executor) { proxy ->
                            analyzeFace(proxy, detector) { face ->
                                if (face != null) {
                                    yaw = (face.headEulerAngleY / 35f).coerceIn(-1f, 1f)
                                    roll = face.headEulerAngleZ.coerceIn(-25f, 25f)
                                    smiling = (face.smilingProbability ?: 0f) > 0.55f
                                } else {
                                    smiling = false
                                }
                            }
                        }
                        provider.unbindAll()
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_FRONT_CAMERA,
                            preview,
                            analysis
                        )
                    }
                }, ContextCompat.getMainExecutor(viewContext))
            }
        }
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val chosen = if (smiling && smileAvatar != null) smileAvatar else avatar
        if (chosen != null) {
            Image(
                bitmap = chosen.asImageBitmap(),
                contentDescription = "Avatar animé par le suivi facial",
                modifier = Modifier.fillMaxSize().padding(20.dp).graphicsLayer {
                    rotationZ = roll
                    rotationY = yaw * 20f
                    scaleX = 1f - (kotlin.math.abs(yaw) * 0.05f)
                },
                contentScale = ContentScale.Fit
            )
        } else {
            Text("Importe un avatar pour activer l’aperçu.", color = Muted, fontSize = 12.sp)
        }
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
