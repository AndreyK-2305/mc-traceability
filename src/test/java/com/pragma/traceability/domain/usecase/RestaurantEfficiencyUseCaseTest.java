package com.pragma.traceability.domain.usecase;

import com.pragma.traceability.domain.exception.InvalidTraceabilityEventException;
import com.pragma.traceability.domain.model.OrderStatus;
import com.pragma.traceability.domain.model.RestaurantEfficiency.Employee;
import com.pragma.traceability.domain.model.TraceabilityEvent;
import com.pragma.traceability.domain.spi.ITraceabilityPersistencePort;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;
import java.util.List;
import java.util.stream.Stream;

import static com.pragma.traceability.domain.model.OrderStatus.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class RestaurantEfficiencyUseCaseTest {
    private final ITraceabilityPersistencePort persistence = mock(ITraceabilityPersistencePort.class);
    private final RestaurantEfficiencyUseCase useCase = new RestaurantEfficiencyUseCase(persistence);

    @Test
    void averagesOnlyValidDeliveredHistoriesAndGroupsByEmployeeId() {
        var events = Stream.of(delivered(1, 9, 100, 40, "old@local.test"),
                delivered(2, 9, 160, 70, "shared@local.test"),
                delivered(3, 8, 190, 80, "shared@local.test"),
                List.of(event(4, 1, 0, PENDING, null, null), event(4, 1, 6, CANCELLED, null, null),
                        event(5, 1, 12, IN_PREPARATION, 9L, "old@local.test"),
                        event(6, 2, 0, PENDING, null, null)))
                .flatMap(List::stream).toList().reversed();
        when(persistence.findByRestaurantId(1)).thenReturn(events);

        var result = useCase.getEfficiency(1);
        assertThat(result.totalDeliveredOrders()).isEqualTo(3);
        assertThat(result.averageOrderDurationSeconds()).isEqualTo(150);
        assertThat(result.orders()).hasSize(5);
        assertThat(result.orders().getFirst().totalDurationSeconds()).isEqualTo(100);
        assertThat(result.orders().getFirst().preparationDurationSeconds()).isEqualTo(40);
        assertThat(result.orders().get(3).status()).isEqualTo(CANCELLED);
        assertThat(result.orders().get(4).status()).isEqualTo(IN_PREPARATION);
        assertThat(result.employees()).containsExactly(
                new Employee(9L, "shared@local.test", 2L, 130.0, 55.0),
                new Employee(8L, "shared@local.test", 1L, 190.0, 80.0));
    }

    @Test
    void partialDeliveryCountsButCannotProduceTotalAndReversedPreparationIsIgnored() {
        when(persistence.findByRestaurantId(1)).thenReturn(List.of(
                event(1, 1, 20, READY, 8L, "employee@local.test"),
                event(1, 1, 30, IN_PREPARATION, 8L, "employee@local.test"),
                event(1, 1, 40, DELIVERED, 8L, "employee@local.test")));

        var result = useCase.getEfficiency(1);
        assertThat(result.totalDeliveredOrders()).isEqualTo(1);
        assertThat(result.averageOrderDurationSeconds()).isNull();
        assertThat(result.orders().getFirst().totalDurationSeconds()).isNull();
        assertThat(result.orders().getFirst().preparationDurationSeconds()).isNull();
        assertThat(result.employees()).containsExactly(new Employee(8L, "employee@local.test", 1L, null, null));
    }

    @Test
    void partialHistoryCanStillMeasureObservedPreparation() {
        when(persistence.findByRestaurantId(1)).thenReturn(
                delivered(1, 8, 100, 40, "employee@local.test").subList(1, 4));
        var result = useCase.getEfficiency(1);
        assertThat(result.orders().getFirst().totalDurationSeconds()).isNull();
        assertThat(result.orders().getFirst().preparationDurationSeconds()).isEqualTo(40);
        assertThat(result.employees().getFirst().averagePreparationDurationSeconds()).isEqualTo(40);
    }

    @Test
    void equalEventTimestampsFollowLifecycleAndProduceZeroSeconds() {
        when(persistence.findByRestaurantId(1)).thenReturn(List.of(
                event(1, 1, 0, DELIVERED, 8L, "employee@local.test"),
                event(1, 1, 0, PENDING, null, null),
                event(1, 1, 0, READY, 8L, "employee@local.test"),
                event(1, 1, 0, IN_PREPARATION, 8L, "employee@local.test")));

        var result = useCase.getEfficiency(1);
        assertThat(result.totalDeliveredOrders()).isEqualTo(1);
        assertThat(result.orders().getFirst().totalDurationSeconds()).isZero();
        assertThat(result.orders().getFirst().preparationDurationSeconds()).isZero();
        assertThat(result.averageOrderDurationSeconds()).isZero();
    }

    @Test
    void noHistoryAndInvalidRestaurant() {
        var result = useCase.getEfficiency(1);
        assertThat(result.totalDeliveredOrders()).isZero();
        assertThat(result.averageOrderDurationSeconds()).isNull();
        assertThat(result.orders()).isEmpty();
        assertThat(result.employees()).isEmpty();
        assertThatThrownBy(() -> useCase.getEfficiency(0)).isInstanceOf(InvalidTraceabilityEventException.class);
        verify(persistence, never()).findByRestaurantId(0);
    }

    private static List<TraceabilityEvent> delivered(long order, long employee, long total, long prep, String email) {
        return List.of(event(order, 1, 0, PENDING, null, null),
                event(order, 1, 10, IN_PREPARATION, employee, email),
                event(order, 1, 10 + prep, READY, employee, email),
                event(order, 1, total, DELIVERED, employee, email));
    }

    private static TraceabilityEvent event(long order, long restaurant, long seconds, OrderStatus status,
                                           Long employee, String email) {
        OrderStatus previous = switch (status) {
            case PENDING -> null;
            case IN_PREPARATION, CANCELLED -> PENDING;
            case READY -> IN_PREPARATION;
            case DELIVERED -> READY;
        };
        return new TraceabilityEvent(UUID.randomUUID(), order, 4L, "customer@local.test", restaurant,
                Instant.EPOCH.plusSeconds(seconds), previous, status, employee, email);
    }
}
