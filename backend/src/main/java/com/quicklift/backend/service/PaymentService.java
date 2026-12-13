package com.quicklift.backend.service;

import com.quicklift.backend.dto.PaymentRequest;
import com.quicklift.backend.model.Payment;
import com.quicklift.backend.model.PaymentStatus;
import com.quicklift.backend.model.Trip;
import com.quicklift.backend.model.User;
import com.quicklift.backend.model.UserRole;
import com.quicklift.backend.repository.PaymentRepository;
import com.quicklift.backend.repository.TripRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final TripRepository tripRepository;
    private final NotificationService notificationService;
    private final TripService tripService;

    public PaymentService(
        PaymentRepository paymentRepository,
        TripRepository tripRepository,
        NotificationService notificationService,
        TripService tripService
    ) {
        this.paymentRepository = paymentRepository;
        this.tripRepository = tripRepository;
        this.notificationService = notificationService;
        this.tripService = tripService;
    }

    @Transactional
    public Payment createSimulatedPayment(PaymentRequest request, User actor) {
        Trip trip = tripRepository.findByIdForUpdate(request.getTripId())
            .orElseThrow(() -> new IllegalArgumentException("Trip not found"));
        requireTripPaymentAccess(trip, actor);
        String method = tripService.normalizePaymentMethod(request.getMethod());
        String key = request.getIdempotencyKey();
        if (key != null && !key.isBlank()) {
            var existing = paymentRepository.findByIdempotencyKey(key);
            if (existing.isPresent()) {
                Payment previous = existing.get();
                if (!trip.getId().equals(previous.getTrip().getId()) || !method.equals(previous.getMethod())) {
                    throw new IllegalStateException("Payment key already used for a different request");
                }
                return previous;
            }
        }
        if (trip.getStatus() != com.quicklift.backend.model.TripStatus.COMPLETED || trip.isPaid()) {
            throw new IllegalStateException("Only completed, unpaid trips can be paid");
        }
        if (trip.getFare() == null || trip.getFare().signum() <= 0) {
            throw new IllegalStateException("A positive fare is required");
        }

        Payment payment = new Payment();
        payment.setTrip(trip);
        payment.setAmount(trip.getFare());
        payment.setMethod(method);
        payment.setStatus(PaymentStatus.SUCCEEDED);
        payment.setProvider("SIMULATED");
        payment.setProviderReference("SIM-" + trip.getId() + "-" + System.currentTimeMillis());
        payment.setIdempotencyKey(key == null || key.isBlank() ? null : key);
        Payment savedPayment = paymentRepository.save(payment);

        trip.setPaymentMethod(payment.getMethod());
        trip.setPaid(true);
        tripRepository.save(trip);
        notificationService.create(
            trip.getUser(),
            "PAYMENT_SUCCEEDED",
            "Payment complete",
            "Your QuickLift payment was completed successfully.",
            "/history",
            trip.getId()
        );
        return savedPayment;
    }

    public Payment findById(Long paymentId, User actor) {
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        requirePaymentAccess(payment, actor);
        return payment;
    }

    public List<Payment> findByTrip(Long tripId, User actor) {
        Trip trip = tripRepository.findById(tripId)
            .orElseThrow(() -> new IllegalArgumentException("Trip not found"));
        requireTripViewAccess(trip, actor);
        return paymentRepository.findByTripId(tripId);
    }

    private void requirePaymentAccess(Payment payment, User actor) {
        requireTripViewAccess(payment.getTrip(), actor);
    }

    private void requireTripPaymentAccess(Trip trip, User actor) {
        if (actor.getRole() == UserRole.ADMIN || trip.getUser().getId().equals(actor.getId())) {
            return;
        }
        throw new org.springframework.security.access.AccessDeniedException("Cannot pay for this trip");
    }

    private void requireTripViewAccess(Trip trip, User actor) {
        if (actor.getRole() == UserRole.ADMIN || trip.getUser().getId().equals(actor.getId())) {
            return;
        }
        if (trip.getDriver() != null && trip.getDriver().getUser().getId().equals(actor.getId())) {
            return;
        }
        throw new org.springframework.security.access.AccessDeniedException("Cannot access this payment");
    }
}
