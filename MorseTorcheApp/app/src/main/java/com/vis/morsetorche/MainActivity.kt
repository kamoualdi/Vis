package com.vis.morsetorche

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.vis.morsetorche.morse.MorseCodec
import com.vis.morsetorche.morse.MorseLanguage
import com.vis.morsetorche.torch.MorseTorchController
import com.vis.morsetorche.torch.TorchState
import com.vis.morsetorche.ui.theme.CoralError
import com.vis.morsetorche.ui.theme.CyanAccent
import com.vis.morsetorche.ui.theme.EmeraldOk
import com.vis.morsetorche.ui.theme.MorseTorcheTheme
import com.vis.morsetorche.ui.theme.NavyBg
import com.vis.morsetorche.ui.theme.NavySurface
import com.vis.morsetorche.ui.theme.NavySurfaceVariant
import com.vis.morsetorche.ui.theme.TorchAmber
import com.vis.morsetorche.ui.theme.TorchGlow
import com.vis.morsetorche.voice.VoiceLanguage
import com.vis.morsetorche.voice.VoiceState
import com.vis.morsetorche.voice.VoiceTranscriber
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private lateinit var torchController: MorseTorchController
    private lateinit var voiceTranscriber: VoiceTranscriber

    private var onVoiceTextCaptured: ((String) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        torchController = MorseTorchController(this)
        voiceTranscriber = VoiceTranscriber(this) { recognizedText ->
            onVoiceTextCaptured?.invoke(recognizedText)
        }

        setContent {
            MorseTorcheTheme {
                MorseTorcheApp(
                    torchController = torchController,
                    voiceTranscriber = voiceTranscriber,
                    registerVoiceCallback = { cb -> onVoiceTextCaptured = cb }
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        torchController.stop()
        voiceTranscriber.stopListening()
    }

    override fun onDestroy() {
        super.onDestroy()
        torchController.release()
        voiceTranscriber.release()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MorseTorcheApp(
    torchController: MorseTorchController,
    voiceTranscriber: VoiceTranscriber,
    registerVoiceCallback: ((String) -> Unit) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var inputText by remember { mutableStateOf("SOS Bonjour") }
    var selectedMorseLang by remember { mutableStateOf(MorseLanguage.AUTO) }
    var selectedVoiceLang by remember { mutableStateOf(VoiceLanguage.FRENCH) }
    var wpm by remember { mutableIntStateOf(12) }
    var loopEnabled by remember { mutableStateOf(false) }
    var beepEnabled by remember { mutableStateOf(true) }
    var autoBroadcastVoice by remember { mutableStateOf(false) }

    val torchState by torchController.state.collectAsState()
    val voiceState by voiceTranscriber.state.collectAsState()

    val encodeResult = remember(inputText, selectedMorseLang) {
        MorseCodec.encode(inputText, selectedMorseLang)
    }

    registerVoiceCallback { spokenText ->
        inputText = spokenText
        if (selectedVoiceLang == VoiceLanguage.FRENCH) {
            selectedMorseLang = MorseLanguage.FRENCH
        } else {
            selectedMorseLang = MorseLanguage.ARABIC
        }
        if (autoBroadcastVoice) {
            val encoded = MorseCodec.encode(spokenText, selectedMorseLang)
            if (encoded.tokens.isNotEmpty()) {
                torchController.startTransmission(
                    tokens = encoded.tokens,
                    wpm = wpm,
                    loop = loopEnabled,
                    beepEnabled = beepEnabled
                )
            }
        }
    }

    Scaffold(
        containerColor = NavyBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Morse Torche FR / AR",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = torchState.statusMessage,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TorchStatusBadge(
                        isTorchOn = torchState.isTorchOn,
                        onClick = { torchController.toggleManualTorch() }
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyBg,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = NavySurface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.FlashlightOn, contentDescription = null) },
                    label = { Text("Émetteur") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.Translate, contentDescription = null) },
                    label = { Text("Transcripteur") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.MenuBook, contentDescription = null) },
                    label = { Text("Guide FR/AR") }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> EmitterScreen(
                    inputText = inputText,
                    onInputTextChange = { inputText = it },
                    selectedMorseLang = selectedMorseLang,
                    onSelectMorseLang = { selectedMorseLang = it },
                    selectedVoiceLang = selectedVoiceLang,
                    onSelectVoiceLang = { selectedVoiceLang = it },
                    wpm = wpm,
                    onWpmChange = { wpm = it },
                    loopEnabled = loopEnabled,
                    onLoopChange = { loopEnabled = it },
                    beepEnabled = beepEnabled,
                    onBeepChange = { beepEnabled = it },
                    autoBroadcastVoice = autoBroadcastVoice,
                    onAutoBroadcastChange = { autoBroadcastVoice = it },
                    encodeResult = encodeResult,
                    torchState = torchState,
                    voiceState = voiceState,
                    onStartTorch = {
                        torchController.startTransmission(
                            tokens = encodeResult.tokens,
                            wpm = wpm,
                            loop = loopEnabled,
                            beepEnabled = beepEnabled
                        )
                    },
                    onStopTorch = { torchController.stop() },
                    onStartVoice = { voiceTranscriber.startListening(selectedVoiceLang) },
                    onStopVoice = { voiceTranscriber.stopListening() }
                )

                1 -> TranscriberScreen(
                    onSendToEmitter = { text, lang ->
                        inputText = text
                        selectedMorseLang = lang
                        selectedTab = 0
                    }
                )

                2 -> GuideScreen(
                    onTestChar = { ch, lang ->
                        inputText = ch
                        selectedMorseLang = lang
                        selectedTab = 0
                    }
                )
            }
        }
    }
}

@Composable
fun TorchStatusBadge(isTorchOn: Boolean, onClick: () -> Unit) {
    val bgColor by animateColorAsState(
        targetValue = if (isTorchOn) TorchAmber else NavySurfaceVariant,
        label = "torchBadgeColor"
    )
    val contentColor = if (isTorchOn) Color(0xFF1A1200) else Color(0xFFCBD5E1)

    Row(
        modifier = Modifier
            .padding(end = 12.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
            contentDescription = "Torche",
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isTorchOn) "ALLUMÉE" else "ÉTEINTE",
            color = contentColor,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmitterScreen(
    inputText: String,
    onInputTextChange: (String) -> Unit,
    selectedMorseLang: MorseLanguage,
    onSelectMorseLang: (MorseLanguage) -> Unit,
    selectedVoiceLang: VoiceLanguage,
    onSelectVoiceLang: (VoiceLanguage) -> Unit,
    wpm: Int,
    onWpmChange: (Int) -> Unit,
    loopEnabled: Boolean,
    onLoopChange: (Boolean) -> Unit,
    beepEnabled: Boolean,
    onBeepChange: (Boolean) -> Unit,
    autoBroadcastVoice: Boolean,
    onAutoBroadcastChange: (Boolean) -> Unit,
    encodeResult: com.vis.morsetorche.morse.MorseEncodeResult,
    torchState: TorchState,
    voiceState: VoiceState,
    onStartTorch: () -> Unit,
    onStopTorch: () -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit
) {
    val context = LocalContext.current
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoice()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Language & Text Input Card
        Card(
            colors = CardDefaults.cardColors(containerColor = NavySurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Texte à traduire",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Détecté : ${encodeResult.detectedLanguage.label}",
                        fontSize = 12.sp,
                        color = CyanAccent
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MorseLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = selectedMorseLang == lang,
                            onClick = { onSelectMorseLang(lang) },
                            label = { Text(lang.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputTextChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Écrivez en français ou en arabe…") },
                    trailingIcon = {
                        if (inputText.isNotEmpty()) {
                            IconButton(onClick = { onInputTextChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Effacer")
                            }
                        }
                    },
                    minLines = 2,
                    maxLines = 4
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("SOS", "Bonjour", "Merci", "مرحبا", "أهلا وسهلا").forEach { sample ->
                        AssistChip(
                            onClick = { onInputTextChange(sample) },
                            label = { Text(sample) }
                        )
                    }
                }
            }
        }

        // 2. Voice Recognition & Live Transcriber Card
        Card(
            colors = CardDefaults.cardColors(containerColor = NavySurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = CyanAccent
                    )
                    Text(
                        text = "Reconnaissance vocale & Transcripteur",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoiceLanguage.entries.forEach { vLang ->
                        FilterChip(
                            selected = selectedVoiceLang == vLang,
                            onClick = { onSelectVoiceLang(vLang) },
                            label = { Text(vLang.label) }
                        )
                    }
                }

                val micScale by animateFloatAsState(
                    targetValue = if (voiceState.isListening) 1f + (voiceState.rmsDb / 40f) else 1f,
                    label = "micPulse"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .scale(micScale)
                            .clip(CircleShape)
                            .background(if (voiceState.isListening) CoralError else CyanAccent)
                            .clickable {
                                if (voiceState.isListening) {
                                    onStopVoice()
                                } else {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        onStartVoice()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (voiceState.isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = "Microphone",
                            tint = Color(0xFF0B1220),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = voiceState.statusMessage,
                            fontWeight = FontWeight.Medium,
                            color = if (voiceState.errorMessage != null) CoralError else MaterialTheme.colorScheme.onSurface
                        )
                        val liveText = voiceState.partialTranscript.ifEmpty { voiceState.finalTranscript }
                        if (liveText.isNotEmpty()) {
                            Text(
                                text = "Transcription : \"$liveText\"",
                                fontSize = 13.sp,
                                color = EmeraldOk
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Diffuser automatiquement après la dictée",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = autoBroadcastVoice,
                        onCheckedChange = onAutoBroadcastChange
                    )
                }
            }
        }

        // 3. Morse Preview with Active Token Highlighting
        Card(
            colors = CardDefaults.cardColors(containerColor = NavySurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Signal Morse (${encodeResult.tokens.size} symboles)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    if (torchState.isTransmitting) {
                        Text(
                            text = "${(torchState.progress * 100).roundToInt()}%",
                            color = TorchAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (torchState.isTransmitting) {
                    LinearProgressIndicator(
                        progress = { torchState.progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = TorchAmber,
                        trackColor = NavySurfaceVariant
                    )
                }

                if (encodeResult.tokens.isEmpty()) {
                    Text(
                        text = "Entrez ou dictez un message pour voir le code Morse.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        encodeResult.tokens.forEachIndexed { index, token ->
                            val isActive = index == torchState.currentTokenIndex && torchState.isTransmitting
                            val bg = when {
                                isActive && torchState.isTorchOn -> TorchAmber
                                isActive -> TorchGlow.copy(alpha = 0.35f)
                                else -> NavySurfaceVariant
                            }
                            val fg = if (isActive && torchState.isTorchOn) {
                                Color(0xFF1A1200)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }

                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (token.isWordSeparator) "␣" else token.sourceChar.toString(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = fg
                                )
                                Text(
                                    text = token.morse.replace('.', '•').replace('-', '−'),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    color = if (isActive && torchState.isTorchOn) Color(0xFF1A1200) else TorchAmber
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Flashlight Controls & Speed
        Card(
            colors = CardDefaults.cardColors(containerColor = NavySurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val glowColor by animateColorAsState(
                    targetValue = if (torchState.isTorchOn) TorchAmber else NavySurfaceVariant,
                    label = "visualTorchGlow"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(glowColor.copy(alpha = if (torchState.isTorchOn) 0.25f else 0.5f))
                        .border(
                            width = 1.dp,
                            color = if (torchState.isTorchOn) TorchAmber else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FlashlightOn,
                        contentDescription = null,
                        tint = if (torchState.isTorchOn) TorchAmber else Color(0xFF64748B),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (torchState.isTorchOn) "SIGNAL LUMINEUX ACTIF" else "Signal lumineux en veille",
                        fontWeight = FontWeight.Bold,
                        color = if (torchState.isTorchOn) TorchGlow else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Vitesse de diffusion", fontSize = 14.sp)
                        Text(
                            text = "$wpm WPM (${1200 / wpm} ms/point)",
                            fontSize = 14.sp,
                            color = TorchAmber,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = wpm.toFloat(),
                        onValueChange = { onWpmChange(it.roundToInt()) },
                        valueRange = 5f..25f,
                        steps = 19
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = loopEnabled,
                        onClick = { onLoopChange(!loopEnabled) },
                        label = { Text("Boucle") },
                        leadingIcon = { Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    FilterChip(
                        selected = beepEnabled,
                        onClick = { onBeepChange(!beepEnabled) },
                        label = { Text("Bip audio") },
                        leadingIcon = {
                            Icon(
                                if (beepEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onStartTorch,
                        enabled = encodeResult.tokens.isNotEmpty() && !torchState.isTransmitting,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TorchAmber,
                            contentColor = Color(0xFF1A1200)
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Diffuser par torche", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onStopTorch,
                        enabled = torchState.isTransmitting || torchState.isTorchOn
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Stop")
                    }
                }
            }
        }
    }
}

@Composable
fun TranscriberScreen(
    onSendToEmitter: (String, MorseLanguage) -> Unit
) {
    var morseInput by remember { mutableStateOf("... --- ...") }
    var targetLang by remember { mutableStateOf(MorseLanguage.FRENCH) }

    val decodedText = remember(morseInput, targetLang) {
        MorseCodec.decode(morseInput, targetLang)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = NavySurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Transcripteur Morse → Texte",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    text = "Saisissez ou tapez du code Morse (• et −) pour le transcrire en français ou en arabe.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(MorseLanguage.FRENCH, MorseLanguage.ARABIC).forEach { lang ->
                        FilterChip(
                            selected = targetLang == lang,
                            onClick = { targetLang = lang },
                            label = { Text(lang.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = morseInput,
                    onValueChange = { morseInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Code Morse (. - /)") },
                    minLines = 2
                )

                // Tactile Morse Pad
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { morseInput += "." },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("• Point", fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(
                        onClick = { morseInput += "-" },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("− Trait", fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { morseInput += " " },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Espace lettre")
                    }
                    OutlinedButton(
                        onClick = { morseInput += " / " },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("/ Mot")
                    }
                    IconButton(onClick = {
                        if (morseInput.isNotEmpty()) {
                            morseInput = morseInput.dropLast(1)
                        }
                    }) {
                        Icon(Icons.Rounded.Backspace, contentDescription = "Retour")
                    }
                    IconButton(onClick = { morseInput = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Effacer")
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = NavySurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Texte transcrit :",
                    fontSize = 14.sp,
                    color = CyanAccent
                )
                Text(
                    text = decodedText.ifEmpty { "—" },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = if (targetLang == MorseLanguage.ARABIC) TextAlign.End else TextAlign.Start
                )

                Button(
                    onClick = { onSendToEmitter(decodedText, targetLang) },
                    enabled = decodedText.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TorchAmber,
                        contentColor = Color(0xFF1A1200)
                    )
                ) {
                    Icon(Icons.Rounded.FlashlightOn, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Diffuser ce texte avec la torche", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuideScreen(onTestChar: (String, MorseLanguage) -> Unit) {
    var showArabic by remember { mutableStateOf(false) }

    val entries = remember(showArabic) {
        if (showArabic) {
            MorseCodec.arabicMorseMap.entries.toList()
        } else {
            MorseCodec.frenchMorseMap.entries.toList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Alphabet Morse (FR & AR)",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )
        Text(
            text = "Touchez un caractère pour le tester dans l'émetteur.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !showArabic,
                onClick = { showArabic = false },
                label = { Text("Français / Latin") }
            )
            FilterChip(
                selected = showArabic,
                onClick = { showArabic = true },
                label = { Text("العربية (Arabe)") }
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            entries.forEach { (ch, code) ->
                Column(
                    modifier = Modifier
                        .width(96.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NavySurface)
                        .clickable {
                            onTestChar(
                                ch.toString(),
                                if (showArabic) MorseLanguage.ARABIC else MorseLanguage.FRENCH
                            )
                        }
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = ch.toString(),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = code.replace('.', '•').replace('-', '−'),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = TorchAmber
                    )
                }
            }
        }
    }
}
