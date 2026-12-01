package com.pragma.traceability.domain.usecase;

import com.pragma.traceability.domain.api.IRestaurantEfficiencyServicePort;
import com.pragma.traceability.domain.exception.InvalidTraceabilityEventException;
import com.pragma.traceability.domain.model.OrderStatus;
import com.pragma.traceability.domain.model.RestaurantEfficiency;
import com.pragma.traceability.domain.model.RestaurantEfficiency.Employee;
import com.pragma.traceability.domain.model.RestaurantEfficiency.Order;
import com.pragma.traceability.domain.model.RestaurantEfficiency.Transition;
import com.pragma.traceability.domain.model.TraceabilityEvent;
import com.pragma.traceability.domain.spi.ITraceabilityPersistencePort;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class RestaurantEfficiencyUseCase implements IRestaurantEfficiencyServicePort {
    private static final List<OrderStatus> DELIVERY_SEQUENCE = List.of(
            OrderStatus.PENDING, OrderStatus.IN_PREPARATION, OrderStatus.READY, OrderStatus.DELIVERED);

    private final ITraceabilityPersistencePort persistence;

    public RestaurantEfficiencyUseCase(ITraceabilityPersistencePort persistence) {
        this.persistence = persistence;
    }

    @Override
    public RestaurantEfficiency getEfficiency(long restaurantId) {
        if (restaurantId <= 0) {
            throw new InvalidTraceabilityEventException("Restaurant ID must be positive");
        }
        List<TraceabilityEvent> events = persistence.findByRestaurantId(restaurantId).stream()
                .filter(event -> event.restaurantId() == restaurantId)
                .sorted(TraceabilityUseCase.HISTORY_ORDER)
                .toList();
        var histories = events.stream().collect(Collectors.groupingBy(
                TraceabilityEvent::orderId, TreeMap::new, Collectors.toList()));
        List<Order> orders = histories.values().stream().map(RestaurantEfficiencyUseCase::summarize).toList();
        List<Order> delivered = orders.stream().filter(order -> order.status() == OrderStatus.DELIVERED).toList();
        return new RestaurantEfficiency(restaurantId, (long) delivered.size(),
                average(delivered.stream().map(Order::totalDurationSeconds)), orders, employees(events, delivered));
    }

    private static List<Employee> employees(List<TraceabilityEvent> events, List<Order> delivered) {
        var emails = events.stream()
                .filter(event -> event.employeeId() != null && event.employeeEmail() != null)
                .collect(Collectors.toMap(TraceabilityEvent::employeeId, TraceabilityEvent::employeeEmail,
                        (earlier, later) -> later));
        var byEmployee = delivered.stream().filter(order -> order.employeeId() != null)
                .collect(Collectors.groupingBy(Order::employeeId));
        return byEmployee.entrySet().stream().map(entry -> {
            Long id = entry.getKey();
            List<Order> assigned = entry.getValue();
            return new Employee(id, emails.get(id), (long) assigned.size(),
                    average(assigned.stream().map(Order::totalDurationSeconds)),
                    average(assigned.stream().map(Order::preparationDurationSeconds)));
        }).sorted(Comparator.comparing(Employee::averageOrderDurationSeconds,
                Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(Employee::employeeId)).toList();
    }

    private static Order summarize(List<TraceabilityEvent> history) {
        TraceabilityEvent last = history.getLast();
        List<OrderStatus> statuses = history.stream().map(TraceabilityEvent::newStatus).toList();
        Long total = statuses.equals(DELIVERY_SEQUENCE) ? secondsBetween(history.getFirst(), last) : null;
        TraceabilityEvent started = uniqueEvent(history, OrderStatus.IN_PREPARATION);
        TraceabilityEvent ready = uniqueEvent(history, OrderStatus.READY);
        Long preparation = started != null && ready != null
                && Objects.equals(started.employeeId(), ready.employeeId())
                && Objects.equals(started.employeeId(), last.employeeId()) ? secondsBetween(started, ready) : null;
        List<Transition> transitions = history.stream().map(event ->
                new Transition(event.previousStatus(), event.newStatus(), event.occurredAt())).toList();
        return new Order(last.orderId(), last.newStatus(), last.employeeId(), transitions, total, preparation);
    }

    private static TraceabilityEvent uniqueEvent(List<TraceabilityEvent> history, OrderStatus status) {
        List<TraceabilityEvent> matches = history.stream().filter(event -> event.newStatus() == status).toList();
        return matches.size() == 1 ? matches.getFirst() : null;
    }

    private static Long secondsBetween(TraceabilityEvent from, TraceabilityEvent to) {
        Duration duration = Duration.between(from.occurredAt(), to.occurredAt());
        return duration.isNegative() ? null : duration.toSeconds();
    }

    private static Double average(Stream<Long> values) {
        var average = values.filter(Objects::nonNull).mapToDouble(Long::doubleValue).average();
        return average.isPresent() ? average.getAsDouble() : null;
    }
}
