package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.SoundManager
import com.example.ui.screens.*
import com.example.ui.theme.IroncrownTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IroncrownTheme {
                IroncrownApp()
            }
        }
    }
}

@Composable
fun IroncrownApp(viewModel: GameViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> SoundManager.onAppResumed()
                Lifecycle.Event.ON_PAUSE -> SoundManager.onAppPaused()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (uiState.screen) {
            AppScreen.TITLE -> {
                TitleScreen(
                    savedCampaigns = uiState.savedCampaigns,
                    onNewCampaign = viewModel::openCharacterCreation,
                    onLoadCampaign = viewModel::loadSavedCampaign,
                    onDeleteCampaign = viewModel::deleteSavedCampaign
                )
            }

            AppScreen.CHARACTER_CREATION -> {
                CharacterCreationScreen(
                    onBack = viewModel::goToTitle,
                    onConfirmCreate = viewModel::startNewCampaign
                )
            }

            AppScreen.CAMPAIGN_MAP -> {
                val camp = uiState.campaign
                if (camp != null) {
                    CampaignMapScreen(
                        campaign = camp,
                        selectedPartyId = uiState.selectedPartyId,
                        pendingBriefing = uiState.pendingBriefing,
                        lastBattleResult = uiState.lastBattleResult,
                        onMarchToPoint = viewModel::marchToPoint,
                        onJoystickMove = viewModel::updateMapJoystick,
                        onSelectSettlement = viewModel::marchToSettlement,
                        onEnterSettlement = viewModel::enterSettlementDirectly,
                        onSelectParty = viewModel::selectOrChaseParty,
                        onClearSelectedParty = viewModel::clearSelectedParty,
                        onChaseParty = viewModel::chaseParty,
                        onRaidOrAttackParty = viewModel::raidOrAttackParty,
                        onExtortCaravan = viewModel::extortCaravan,
                        onRecallCommander = viewModel::recallCommanderParty,
                        onSendGift = viewModel::sendDiplomaticGift,
                        onProposePeace = viewModel::proposePeaceWithFaction,
                        onDeclareWar = viewModel::declareWarOnFaction,
                        onTogglePause = viewModel::togglePause,
                        onSetTimeSpeed = viewModel::setTimeSpeed,
                        onOpenPartyAndClan = viewModel::openPartyAndClan,
                        onToggleSoundMute = viewModel::toggleSoundMute,
                        onSaveCampaign = viewModel::saveCurrentCampaign,
                        onLaunchLiveBattle = viewModel::launchLiveBattle,
                        onAutoResolveBattle = viewModel::autoResolvePendingBattle,
                        onDismissBriefing = viewModel::closeSubScreenToMap,
                        onDismissBattleResult = viewModel::dismissBattleResult,
                        onExitToTitle = viewModel::goToTitle
                    )
                }
            }

            AppScreen.SETTLEMENT -> {
                val camp = uiState.campaign
                val sid = uiState.activeSettlementId
                if (camp != null && sid != null) {
                    SettlementScreen(
                        campaign = camp,
                        settlementId = sid,
                        onBackToMap = viewModel::closeSubScreenToMap,
                        onWaitInSettlement = viewModel::waitInSettlement,
                        onBesiegeSettlement = viewModel::startSiegeAssault,
                        onBuyGood = viewModel::buyTradeGood,
                        onSellGood = viewModel::sellTradeGood,
                        onBuyGear = viewModel::buyAndEquipItem,
                        onRecruitTroop = viewModel::recruitTroop,
                        onHireCompanion = viewModel::hireCompanion,
                        onRansomPrisoners = viewModel::ransomAllPrisoners,
                        onBuyWorkshop = viewModel::buyWorkshop,
                        onAcceptQuest = viewModel::acceptTownQuest,
                        onClaimQuest = viewModel::claimQuestReward,
                        onStartTournament = viewModel::openTournamentLobby,
                        onJoinMercenary = viewModel::joinFactionAsMercenary,
                        onSwearVassal = viewModel::swearVassalage
                    )
                }
            }

            AppScreen.PARTY_AND_CLAN -> {
                val camp = uiState.campaign
                if (camp != null) {
                    PartyAndClanScreen(
                        campaign = camp,
                        initialTab = uiState.initialRosterTab,
                        onBack = viewModel::closeSubScreenToMap,
                        onPromoteTroop = viewModel::promoteTroop,
                        onRecruitPrisoner = viewModel::recruitPrisoner,
                        onCheatAddDenars = viewModel::cheatAddDenars,
                        onUpgradeHeroSkill = viewModel::upgradeHeroSkill,
                        onEquipOwnedGear = viewModel::buyAndEquipItem,
                        onClaimQuest = viewModel::claimQuestReward,
                        onAssignCaptain = viewModel::assignFormationCaptain,
                        onDispatchCommander = viewModel::dispatchCommanderParty,
                        onRecallCommander = viewModel::recallCommanderParty,
                        onRansomLord = viewModel::ransomCapturedLord,
                        onReleaseLord = viewModel::releaseCapturedLord,
                        onPersuadeLord = viewModel::persuadeCapturedLord,
                        onExecuteLord = viewModel::executeCapturedLord,
                        onJoinMercenary = viewModel::joinFactionAsMercenary,
                        onSwearVassal = viewModel::swearVassalage,
                        onDeclareKingdom = viewModel::declareIndependenceOrFoundKingdom,
                        onSendGift = viewModel::sendDiplomaticGift,
                        onDeclareWar = viewModel::declareWarOnFaction,
                        onProposePeace = viewModel::proposePeaceWithFaction,
                        onProposeTreaty = viewModel::proposeTreatyWithFaction,
                        onRecruitNoble = viewModel::recruitRivalNoble,
                        onTogglePolicy = viewModel::toggleKingdomPolicy,
                        onAssembleArmy = viewModel::assembleRoyalArmy
                    )
                }
            }

            AppScreen.TOURNAMENT -> {
                val camp = uiState.campaign
                val session = uiState.activeTournament
                if (camp != null && session != null) {
                    TournamentScreen(
                        campaign = camp,
                        session = session,
                        onSetBet = viewModel::setTournamentBet,
                        onFightRound = viewModel::startTournamentRound,
                        onExitTournament = viewModel::exitTournamentLobby
                    )
                }
            }

            AppScreen.BATTLE -> {
                val battle = uiState.activeBattle
                if (battle != null) {
                    BattleScreen(
                        battle = battle,
                        lastResult = uiState.lastBattleResult,
                        onJoystickMove = viewModel::updateBattleJoystick,
                        onAttack = viewModel::playerBattleAttack,
                        onPowerStrike = viewModel::playerBattlePowerStrike,
                        onSetBlocking = viewModel::setBattleBlocking,
                        onRally = viewModel::playerBattleRally,
                        onSelectFormation = viewModel::selectFormation,
                        onIssueOrder = viewModel::issueFormationOrder,
                        onTapBattlefield = viewModel::placeFormationHoldPoint,
                        onApplyPreset = viewModel::applyBattleTacticalPreset,
                        onBeginBattle = viewModel::beginBattleDeployment,
                        onSkipDeployment = viewModel::skipBattleDeployment,
                        onToggleSpeed = viewModel::toggleBattleSpeed,
                        onRetreat = viewModel::retreatFromBattle,
                        onDismissResult = viewModel::dismissBattleResult
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 72.dp, start = 16.dp, end = 16.dp)
        )
    }
}
