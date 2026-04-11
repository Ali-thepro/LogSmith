package com.logsmith.retrieval.service;

import com.logsmith.retrieval.entity.RetrievalJobStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SelectiveRetrievalStateMachineTest {

    private final SelectiveRetrievalStateMachine stateMachine = new SelectiveRetrievalStateMachine();

    @Test
    void shouldAllowMainHappyPathTransitions() {
        assertThat(stateMachine.canTransition(RetrievalJobStatus.QUEUED, RetrievalJobStatus.RUNNING)).isTrue();
        assertThat(stateMachine.canTransition(RetrievalJobStatus.RUNNING, RetrievalJobStatus.COMPLETED)).isTrue();
        assertThat(stateMachine.canTransition(RetrievalJobStatus.COMPLETED, RetrievalJobStatus.DELETING)).isTrue();
        assertThat(stateMachine.canTransition(RetrievalJobStatus.DELETING, RetrievalJobStatus.EXPIRED)).isTrue();
    }

    @Test
    void shouldAllowCancelAndRetryPaths() {
        assertThat(stateMachine.canTransition(RetrievalJobStatus.RUNNING, RetrievalJobStatus.CANCELLING)).isTrue();
        assertThat(stateMachine.canTransition(RetrievalJobStatus.CANCELLING, RetrievalJobStatus.CANCELLED)).isTrue();
        assertThat(stateMachine.canTransition(RetrievalJobStatus.RUNNING, RetrievalJobStatus.QUEUED)).isTrue();
        assertThat(stateMachine.canTransition(RetrievalJobStatus.DELETE_FAILED, RetrievalJobStatus.DELETING)).isTrue();
    }

    @Test
    void shouldRejectInvalidTransitions() {
        assertThat(stateMachine.canTransition(RetrievalJobStatus.EXPIRED, RetrievalJobStatus.RUNNING)).isFalse();
        assertThat(stateMachine.canTransition(RetrievalJobStatus.CANCELLED, RetrievalJobStatus.QUEUED)).isFalse();
        assertThat(stateMachine.canTransition(RetrievalJobStatus.QUEUED, RetrievalJobStatus.EXPIRED)).isFalse();
    }
}
