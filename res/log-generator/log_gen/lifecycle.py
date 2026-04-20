"""Phase sequencer: startup -> steady -> shutdown, plus simulated restart events."""
import random


class Lifecycle:
    """Live-mode lifecycle. emit startup lines once (<=15), then steady until killed."""

    def __init__(self, startup_count_range=(5, 15)):
        self.phase = "startup"
        self._remaining_startup = random.randint(*startup_count_range)

    def next_phase(self):
        if self.phase == "startup":
            if self._remaining_startup <= 0:
                self.phase = "steady"
            else:
                self._remaining_startup -= 1
        return self.phase

    def enter_shutdown(self):
        self.phase = "shutdown"
