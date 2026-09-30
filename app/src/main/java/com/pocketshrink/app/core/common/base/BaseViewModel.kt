package com.pocketshrink.app.core.common.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 화면의 불변 상태를 나타내는 마커 인터페이스
 */
interface UiState

/**
 * 사용자 상호작용 및 UI 이벤트를 나타내는 마커 인터페이스
 */
interface UiEvent

/**
 * 단발성 부수효과(Navigation, Toast, System Dialog 등)를 나타내는 마커 인터페이스
 */
interface UiSideEffect

/**
 * MVI 패턴을 구현하는 추상 베이스 ViewModel
 */
abstract class BaseViewModel<S : UiState, E : UiEvent, SE : UiSideEffect>(
    initialState: S
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState)
    val uiState: StateFlow<S> = _uiState.asStateFlow()

    private val _sideEffect = Channel<SE>(Channel.BUFFERED)
    val sideEffect = _sideEffect.receiveAsFlow()

    /**
     * UI 이벤트를 처리하는 단일 진입점
     */
    abstract fun onEvent(event: E)

    /**
     * UiState를 원자적으로 갱신
     */
    protected fun setState(reducer: S.() -> S) {
        _uiState.update(reducer)
    }

    /**
     * UI SideEffect 방출
     */
    protected fun emitSideEffect(effect: SE) {
        viewModelScope.launch {
            _sideEffect.send(effect)
        }
    }
}
