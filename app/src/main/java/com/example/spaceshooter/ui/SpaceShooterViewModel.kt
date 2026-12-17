package com.example.spaceshooter.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.spaceshooter.audio.GameAudioManager
import com.example.spaceshooter.audio.SoundEffect
import com.example.spaceshooter.config.ShipId
import com.example.spaceshooter.config.UpgradeType
import com.example.spaceshooter.data.repository.MissionPersistenceResult
import com.example.spaceshooter.data.repository.MissionSummary
import com.example.spaceshooter.data.repository.ProgressionRepository
import com.example.spaceshooter.data.storage.AchievementEntity
import com.example.spaceshooter.data.storage.GameSettings
import com.example.spaceshooter.data.storage.PlayerProfileEntity
import com.example.spaceshooter.data.storage.ProceduralTelemetryRepository
import com.example.spaceshooter.data.storage.RunHistoryEntity
import com.example.spaceshooter.data.storage.SettingsRepository
import com.example.spaceshooter.data.storage.SpaceShooterDatabase
import com.example.spaceshooter.data.storage.VisualQuality
import com.example.spaceshooter.game.GameEngine
import com.example.spaceshooter.game.HudSnapshot
import com.example.spaceshooter.game.components.GameState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SpaceShooterViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SpaceShooterDatabase.getInstance(application)
    private val progressionRepo = ProgressionRepository(database.spaceShooterDao())
    private val settingsRepo = SettingsRepository(application)
    private val telemetryRepo = ProceduralTelemetryRepository(application)
    val audioManager = GameAudioManager(application)

    private val _gameState = MutableStateFlow(GameState.LOADING)
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _hudSnapshot = MutableStateFlow(HudSnapshot())
    val hudSnapshot: StateFlow<HudSnapshot> = _hudSnapshot.asStateFlow()

    private val _lastMissionResult = MutableStateFlow<MissionPersistenceResult?>(null)
    val lastMissionResult: StateFlow<MissionPersistenceResult?> = _lastMissionResult.asStateFlow()

    private val _lastSummary = MutableStateFlow<MissionSummary?>(null)
    val lastSummary: StateFlow<MissionSummary?> = _lastSummary.asStateFlow()

    private val _selectedLevelNumber = MutableStateFlow(1)
    val selectedLevelNumber: StateFlow<Int> = _selectedLevelNumber.asStateFlow()

    private val _frameTick = MutableStateFlow(0L)
    val frameTick: StateFlow<Long> = _frameTick.asStateFlow()

    private var returnStateFromSettings: GameState = GameState.MAIN_MENU
    private var prePauseState: GameState = GameState.PLAYING
    private var missionPersistenceJob: Job? = null

    val profile: StateFlow<PlayerProfileEntity> = progressionRepo.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity())

    val settings: StateFlow<GameSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameSettings())

    val achievements: StateFlow<List<AchievementEntity>> = progressionRepo.achievementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentRuns: StateFlow<List<RunHistoryEntity>> = progressionRepo.recentRunsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val engine: GameEngine = GameEngine(
        onPlaySound = { effect -> audioManager.playSfx(effect) },
        onHapticPulse = { triggerHapticPulse() },
        onStateTransition = { nextState ->
            _gameState.value = nextState
            if (nextState == GameState.GAME_OVER || nextState == GameState.RESULTS) {
                _gameState.value = GameState.RESULTS
            }
        },
        onMissionFinished = { summary ->
            val currentSum = _lastSummary.value
            if (currentSum != null && summary.missionRunId > 0L && currentSum.missionRunId == summary.missionRunId) {
                return@GameEngine
            }
            _lastSummary.value = summary
            missionPersistenceJob = viewModelScope.launch {
                val res = progressionRepo.recordMissionResult(summary)
                telemetryRepo.save(engine.exportProceduralState())
                _lastMissionResult.value = res
            }
        }
    )

    init {
        audioManager.initialize()
        viewModelScope.launch {
            progressionRepo.ensureInitialized()
            engine.restoreProceduralState(telemetryRepo.loadOnce())
            settings.collect { s ->
                audioManager.setVolumes(s.musicVolume, s.sfxVolume)
                engine.updateSettings(s)
            }
        }
        viewModelScope.launch {
            progressionRepo.ensureInitialized()
            _gameState.value = GameState.MAIN_MENU
            audioManager.startMusic()
        }
    }

    fun stepFrame(dt: Float) {
        val state = _gameState.value
        when (state) {
            GameState.PLAYING, GameState.BOSS_ENCOUNTER, GameState.LEVEL_COMPLETE -> {
                _hudSnapshot.value = engine.stepGameplay(dt, state)
            }
            GameState.MAIN_MENU,
            GameState.LEVEL_SELECTION,
            GameState.SHIP_SELECTION,
            GameState.UPGRADES,
            GameState.ACHIEVEMENTS,
            GameState.STATISTICS,
            GameState.SETTINGS -> {
                engine.stepMenuBackground(dt)
            }
            GameState.GAME_OVER,
            GameState.RESULTS -> {
                engine.stepDestructionEffects(dt)
            }
            else -> Unit
        }
        _frameTick.value = _frameTick.value + 1L
    }

    private fun currentEffectiveProfile(): PlayerProfileEntity =
        _lastMissionResult.value?.updatedProfile ?: profile.value

    private inline fun runAfterMissionPersistence(crossinline block: () -> Unit) {
        val activeJob = missionPersistenceJob
        if (activeJob != null && activeJob.isActive) {
            viewModelScope.launch {
                activeJob.join()
                block()
            }
        } else {
            block()
        }
    }

    fun openLevelSelection() {
        runAfterMissionPersistence {
            audioManager.playSfx(SoundEffect.MENU_CLICK)
            engine.cleanupMissionEntities()
            // Keep selection valid (ensure selected level is unlocked)
            val activeProfile = currentEffectiveProfile()
            val currentSel = _selectedLevelNumber.value
            if (!activeProfile.isLevelUnlocked(currentSel)) {
                _selectedLevelNumber.value = activeProfile.highestUnlockedLevel()
            }
            _gameState.value = GameState.LEVEL_SELECTION
        }
    }

    fun selectLevel(levelNumber: Int) {
        if (currentEffectiveProfile().isLevelUnlocked(levelNumber)) {
            audioManager.playSfx(SoundEffect.MENU_CLICK)
            _selectedLevelNumber.value = levelNumber
        }
    }

    fun startNewMission(levelNumber: Int = _selectedLevelNumber.value) {
        val activeProfile = currentEffectiveProfile()
        val safeLevel = if (activeProfile.isLevelUnlocked(levelNumber)) levelNumber else 1
        _selectedLevelNumber.value = safeLevel
        audioManager.playSfx(SoundEffect.MENU_CLICK)
        _lastMissionResult.value = null
        _lastSummary.value = null
        engine.startNewMission(activeProfile, settings.value, startSector = safeLevel)
        _hudSnapshot.value = engine.buildHudSnapshot(GameState.PLAYING)
        _gameState.value = GameState.PLAYING
    }

    fun replayCurrentLevel() {
        val sectorToReplay = engine.currentLevel.sectorNumber
        runAfterMissionPersistence {
            startNewMission(sectorToReplay)
        }
    }

    fun continueNextSector() {
        val finishedSector = engine.currentLevel.sectorNumber
        runAfterMissionPersistence {
            val nextLevel = if (finishedSector < Int.MAX_VALUE) finishedSector + 1 else Int.MAX_VALUE
            if (com.example.spaceshooter.game.levels.LevelCatalog.hasNextCampaignLevel(finishedSector) &&
                currentEffectiveProfile().isLevelUnlocked(nextLevel)
            ) {
                startNewMission(nextLevel)
            } else {
                openLevelSelection()
            }
        }
    }

    fun claimVictoryAndExit() {
        audioManager.playSfx(SoundEffect.MENU_CLICK)
        val summary = _lastSummary.value ?: engine.finishMissionAsVictory()
        _lastSummary.value = summary
        _gameState.value = GameState.RESULTS
    }

    fun pauseGame() {
        val current = _gameState.value
        if (current == GameState.PLAYING || current == GameState.BOSS_ENCOUNTER) {
            prePauseState = current
            engine.touchController.onTouchCancelled()
            _gameState.value = GameState.PAUSED
        }
    }

    fun resumeGame() {
        audioManager.playSfx(SoundEffect.MENU_CLICK)
        if (_gameState.value == GameState.PAUSED) {
            _gameState.value = prePauseState
        }
    }

    fun openSettings(fromPause: Boolean = false) {
        audioManager.playSfx(SoundEffect.MENU_CLICK)
        returnStateFromSettings = if (fromPause) GameState.PAUSED else GameState.MAIN_MENU
        _gameState.value = GameState.SETTINGS
    }

    fun closeSettings() {
        audioManager.playSfx(SoundEffect.MENU_CLICK)
        _gameState.value = returnStateFromSettings
    }

    fun navigateTo(state: GameState) {
        audioManager.playSfx(SoundEffect.MENU_CLICK)
        if (state == GameState.MAIN_MENU || state == GameState.LEVEL_SELECTION) {
            engine.cleanupMissionEntities()
        }
        _gameState.value = state
    }

    fun selectOrUnlockShip(shipId: ShipId) {
        audioManager.playSfx(SoundEffect.MENU_CLICK)
        viewModelScope.launch {
            val currentUnlocked = profile.value.unlockedShipSet()
            if (currentUnlocked.contains(shipId)) {
                progressionRepo.selectShip(shipId)
            } else {
                val ok = progressionRepo.purchaseAndSelectShip(shipId)
                if (ok) audioManager.playSfx(SoundEffect.POWERUP)
            }
        }
    }

    fun purchaseUpgrade(type: UpgradeType) {
        viewModelScope.launch {
            val ok = progressionRepo.purchaseUpgrade(type)
            audioManager.playSfx(if (ok) SoundEffect.POWERUP else SoundEffect.MENU_CLICK)
        }
    }

    fun updateMusicVolume(v: Float) = viewModelScope.launch { settingsRepo.updateMusicVolume(v) }
    fun updateSfxVolume(v: Float) = viewModelScope.launch { settingsRepo.updateSfxVolume(v) }
    fun updateVisualQuality(q: VisualQuality) = viewModelScope.launch { settingsRepo.updateVisualQuality(q) }
    fun updateScreenEffects(e: Boolean) = viewModelScope.launch { settingsRepo.updateScreenEffects(e) }
    fun updateTouchSensitivity(s: Float) = viewModelScope.launch { settingsRepo.updateTouchSensitivity(s) }
    fun updateHaptics(h: Boolean) = viewModelScope.launch { settingsRepo.updateHaptics(h) }

    fun onAppBackgrounded() {
        engine.touchController.onTouchCancelled()
        pauseGame()
        audioManager.pauseMusic()
    }

    fun onAppForegrounded() {
        audioManager.resumeMusic()
    }

    private fun triggerHapticPulse() {
        if (!settings.value.hapticFeedbackEnabled) return
        val app = getApplication<Application>()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(38L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(38L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(38L)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }
}
