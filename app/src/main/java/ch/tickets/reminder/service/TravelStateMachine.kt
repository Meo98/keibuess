package ch.tickets.reminder.service

enum class TravelState {
    IDLE,
    AT_STATION,
    IN_TRAIN,
    LEFT_TRAIN
}

class TravelStateMachine(
    private val onStateChange: (TravelState) -> Unit
) {
    var currentState: TravelState = TravelState.IDLE
        private set

    fun transitionTo(newState: TravelState) {
        if (currentState == newState) return
        currentState = newState
        onStateChange(currentState)
    }

    fun isAtStation() = currentState == TravelState.AT_STATION
    fun isInTrain() = currentState == TravelState.IN_TRAIN
}
