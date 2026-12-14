// package com.travelplan.paymentservice.services;

// import static org.assertj.core.api.Assertions.assertThat;
// import static org.junit.jupiter.api.Assertions.assertThrows;
// import static org.mockito.ArgumentMatchers.any;
// import static org.mockito.Mockito.never;
// import static org.mockito.Mockito.verify;
// import static org.mockito.Mockito.when;

// import java.time.Instant;
// import java.util.Collections;
// import java.util.List;
// import java.util.Optional;

// import org.junit.jupiter.api.DisplayName;
// import org.junit.jupiter.api.Nested;
// import org.junit.jupiter.api.Test;
// import org.junit.jupiter.api.extension.ExtendWith;
// import org.mockito.InjectMocks;
// import org.mockito.Mock;
// import org.mockito.junit.jupiter.MockitoExtension;
// import org.springframework.http.HttpStatus;
// import org.springframework.web.server.ResponseStatusException;

// import com.travelplan.paymentservice.dto.PaymentMethodsDTO.PaymentMethodsInput;
// import com.travelplan.paymentservice.dto.PaymentMethodsDTO.PaymentMethodsOutput;
// import com.travelplan.paymentservice.models.PaymentMethods;
// import com.travelplan.paymentservice.models.enums.PaymentProvider;
// import com.travelplan.paymentservice.repository.PaymentMethodsRepository;

// @ExtendWith(MockitoExtension.class)
// class PaymentMethodsServiceTest {

//     @Mock
//     private PaymentMethodsRepository paymentMethodsRepository;

//     @InjectMocks
//     private PaymentMethodsService paymentMethodsService;

//     @Nested
//     @DisplayName("createPaymentMethod Tests")
//     class CreatePaymentMethodTests {

//         @Test
//         @DisplayName("Should successfully create and return payment method when input is valid")
//         void createPaymentMethod_whenInputIsValid_shouldSaveAndReturnPaymentMethodsOutput() {
//             // Arrange
//             PaymentMethodsInput input = new PaymentMethodsInput(PaymentProvider.STRIPE, "Credit Card via Stripe");
//             Instant now = Instant.now();

//             PaymentMethods savedEntity = PaymentMethods.builder()
//                     .id("pm-stripe-1")
//                     .provider(PaymentProvider.STRIPE)
//                     .description("Credit Card via Stripe")
//                     .build();
//             savedEntity.setCreatedAt(now);
//             savedEntity.setUpdatedAt(now);

//             when(paymentMethodsRepository.existsByProvider(PaymentProvider.STRIPE)).thenReturn(false);
//             when(paymentMethodsRepository.save(any(PaymentMethods.class))).thenReturn(savedEntity);

//             // Act
//             PaymentMethodsOutput result = paymentMethodsService.createPaymentMethod(input);

//             // Assert
//             assertThat(result).isNotNull();
//             assertThat(result.id()).isEqualTo("pm-stripe-1");
//             assertThat(result.provider()).isEqualTo(PaymentProvider.STRIPE);
//             assertThat(result.description()).isEqualTo("Credit Card via Stripe");
//             assertThat(result.created_at()).isEqualTo(now);
//             assertThat(result.updated_at()).isEqualTo(now);

//             verify(paymentMethodsRepository).existsByProvider(PaymentProvider.STRIPE);
//             verify(paymentMethodsRepository).save(any(PaymentMethods.class));
//         }

//         @Test
//         @DisplayName("Should throw BAD_GATEWAY when payment provider is null")
//         void createPaymentMethod_whenProviderIsNull_shouldThrowResponseStatusException() {
//             // Arrange
//             PaymentMethodsInput input = new PaymentMethodsInput(null, "No provider specified");

//             // Act
//             ResponseStatusException exception = assertThrows(
//                     ResponseStatusException.class,
//                     () -> paymentMethodsService.createPaymentMethod(input)
//             );

//             // Assert
//             assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
//             assertThat(exception.getReason()).isEqualTo("Payment provider must be specified.");

//             verify(paymentMethodsRepository, never()).existsByProvider(any());
//             verify(paymentMethodsRepository, never()).save(any());
//         }

//         @Test
//         @DisplayName("Should throw BAD_REQUEST when payment provider already exists")
//         void createPaymentMethod_whenProviderAlreadyExists_shouldThrowResponseStatusException() {
//             // Arrange
//             PaymentMethodsInput input = new PaymentMethodsInput(PaymentProvider.PAYPAL, "PayPal Express");

//             when(paymentMethodsRepository.existsByProvider(PaymentProvider.PAYPAL)).thenReturn(true);

//             // Act
//             ResponseStatusException exception = assertThrows(
//                     ResponseStatusException.class,
//                     () -> paymentMethodsService.createPaymentMethod(input)
//             );

//             // Assert
//             assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
//             assertThat(exception.getReason()).isEqualTo("Payment method with provider PAYPAL already exists.");

//             verify(paymentMethodsRepository).existsByProvider(PaymentProvider.PAYPAL);
//             verify(paymentMethodsRepository, never()).save(any());
//         }
//     }

//     @Nested
//     @DisplayName("getAllPaymentMethods Tests")
//     class GetAllPaymentMethodsTests {

//         @Test
//         @DisplayName("Should return list of payment method outputs when records exist")
//         void getAllPaymentMethods_whenRecordsExist_shouldReturnPaymentMethodsOutputList() {
//             // Arrange
//             Instant now = Instant.now();

//             PaymentMethods stripeMethod = PaymentMethods.builder()
//                     .id("pm-1")
//                     .provider(PaymentProvider.STRIPE)
//                     .description("Stripe Payment")
//                     .build();
//             stripeMethod.setCreatedAt(now);
//             stripeMethod.setUpdatedAt(now);

//             PaymentMethods paypalMethod = PaymentMethods.builder()
//                     .id("pm-2")
//                     .provider(PaymentProvider.PAYPAL)
//                     .description("PayPal Payment")
//                     .build();
//             paypalMethod.setCreatedAt(now);
//             paypalMethod.setUpdatedAt(now);

//             when(paymentMethodsRepository.findAll()).thenReturn(List.of(stripeMethod, paypalMethod));

//             // Act
//             List<PaymentMethodsOutput> result = paymentMethodsService.getAllPaymentMethods();

//             // Assert
//             assertThat(result).hasSize(2);
//             assertThat(result.get(0).id()).isEqualTo("pm-1");
//             assertThat(result.get(0).provider()).isEqualTo(PaymentProvider.STRIPE);
//             assertThat(result.get(0).description()).isEqualTo("Stripe Payment");
//             assertThat(result.get(0).created_at()).isEqualTo(now);
//             assertThat(result.get(0).updated_at()).isEqualTo(now);

//             assertThat(result.get(1).id()).isEqualTo("pm-2");
//             assertThat(result.get(1).provider()).isEqualTo(PaymentProvider.PAYPAL);
//             assertThat(result.get(1).description()).isEqualTo("PayPal Payment");
//             assertThat(result.get(1).created_at()).isEqualTo(now);
//             assertThat(result.get(1).updated_at()).isEqualTo(now);

//             verify(paymentMethodsRepository).findAll();
//         }

//         @Test
//         @DisplayName("Should return empty list when no records exist")
//         void getAllPaymentMethods_whenNoRecordsExist_shouldReturnEmptyList() {
//             // Arrange
//             when(paymentMethodsRepository.findAll()).thenReturn(Collections.emptyList());

//             // Act
//             List<PaymentMethodsOutput> result = paymentMethodsService.getAllPaymentMethods();

//             // Assert
//             assertThat(result).isEmpty();
//             verify(paymentMethodsRepository).findAll();
//         }
//     }

//     @Nested
//     @DisplayName("getPaymentMethod Tests")
//     class GetPaymentMethodTests {

//         @Test
//         @DisplayName("Should return payment method when found by id")
//         void getPaymentMethod_whenFound_shouldReturnPaymentMethodsEntity() {
//             // Arrange
//             String id = "pm-1";
//             PaymentMethods paymentMethod = PaymentMethods.builder()
//                     .id(id)
//                     .provider(PaymentProvider.STRIPE)
//                     .description("Stripe Payment")
//                     .build();

//             when(paymentMethodsRepository.findById(id)).thenReturn(Optional.of(paymentMethod));

//             // Act
//             PaymentMethods result = paymentMethodsService.getPaymentMethod(id);

//             // Assert
//             assertThat(result).isNotNull();
//             assertThat(result.getId()).isEqualTo(id);
//             assertThat(result.getProvider()).isEqualTo(PaymentProvider.STRIPE);
//             assertThat(result.getDescription()).isEqualTo("Stripe Payment");

//             verify(paymentMethodsRepository).findById(id);
//         }

//         @Test
//         @DisplayName("Should throw NOT_FOUND when payment method is not found by id")
//         void getPaymentMethod_whenNotFound_shouldThrowResponseStatusException() {
//             // Arrange
//             String nonExistentId = "unknown-id";
//             when(paymentMethodsRepository.findById(nonExistentId)).thenReturn(Optional.empty());

//             // Act
//             ResponseStatusException exception = assertThrows(
//                     ResponseStatusException.class,
//                     () -> paymentMethodsService.getPaymentMethod(nonExistentId)
//             );

//             // Assert
//             assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
//             assertThat(exception.getReason()).isEqualTo("Whoops! provider not found.");

//             verify(paymentMethodsRepository).findById(nonExistentId);
//         }
//     }

//     @Nested
//     @DisplayName("updatePaymentMethod Tests")
//     class UpdatePaymentMethodTests {

//         @Test
//         @DisplayName("Should successfully update description and return updated output when found")
//         void updatePaymentMethod_whenFound_shouldUpdateAndReturnPaymentMethodsOutput() {
//             // Arrange
//             String id = "pm-1";
//             PaymentMethodsInput input = new PaymentMethodsInput(PaymentProvider.STRIPE, "Updated Stripe Description");
//             Instant createdAt = Instant.now().minusSeconds(3600);
//             Instant updatedAt = Instant.now();

//             PaymentMethods existingMethod = PaymentMethods.builder()
//                     .id(id)
//                     .provider(PaymentProvider.STRIPE)
//                     .description("Old Description")
//                     .build();
//             existingMethod.setCreatedAt(createdAt);
//             existingMethod.setUpdatedAt(createdAt);

//             PaymentMethods updatedEntity = PaymentMethods.builder()
//                     .id(id)
//                     .provider(PaymentProvider.STRIPE)
//                     .description("Updated Stripe Description")
//                     .build();
//             updatedEntity.setCreatedAt(createdAt);
//             updatedEntity.setUpdatedAt(updatedAt);

//             when(paymentMethodsRepository.findById(id)).thenReturn(Optional.of(existingMethod));
//             when(paymentMethodsRepository.save(existingMethod)).thenReturn(updatedEntity);

//             // Act
//             PaymentMethodsOutput result = paymentMethodsService.updatePaymentMethod(id, input);

//             // Assert
//             assertThat(result).isNotNull();
//             assertThat(result.id()).isEqualTo(id);
//             assertThat(result.provider()).isEqualTo(PaymentProvider.STRIPE);
//             assertThat(result.description()).isEqualTo("Updated Stripe Description");
//             assertThat(result.created_at()).isEqualTo(createdAt);
//             assertThat(result.updated_at()).isEqualTo(updatedAt);

//             assertThat(existingMethod.getDescription()).isEqualTo("Updated Stripe Description");

//             verify(paymentMethodsRepository).findById(id);
//             verify(paymentMethodsRepository).save(existingMethod);
//         }

//         @Test
//         @DisplayName("Should throw NOT_FOUND when updating non-existent payment method")
//         void updatePaymentMethod_whenNotFound_shouldThrowResponseStatusException() {
//             // Arrange
//             String nonExistentId = "unknown-id";
//             PaymentMethodsInput input = new PaymentMethodsInput(PaymentProvider.STRIPE, "Updated Description");

//             when(paymentMethodsRepository.findById(nonExistentId)).thenReturn(Optional.empty());

//             // Act
//             ResponseStatusException exception = assertThrows(
//                     ResponseStatusException.class,
//                     () -> paymentMethodsService.updatePaymentMethod(nonExistentId, input)
//             );

//             // Assert
//             assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
//             assertThat(exception.getReason()).isEqualTo("Whoops! provider not found.");

//             verify(paymentMethodsRepository).findById(nonExistentId);
//             verify(paymentMethodsRepository, never()).save(any());
//         }
//     }

//     @Nested
//     @DisplayName("deletePaymentMethod Tests")
//     class DeletePaymentMethodTests {

//         @Test
//         @DisplayName("Should successfully delete payment method when found by id")
//         void deletePaymentMethod_whenFound_shouldDeleteEntity() {
//             // Arrange
//             String id = "pm-1";
//             PaymentMethods existingMethod = PaymentMethods.builder()
//                     .id(id)
//                     .provider(PaymentProvider.STRIPE)
//                     .description("Stripe Payment")
//                     .build();

//             when(paymentMethodsRepository.findById(id)).thenReturn(Optional.of(existingMethod));

//             // Act
//             paymentMethodsService.deletePaymentMethod(id);

//             // Assert
//             verify(paymentMethodsRepository).findById(id);
//             verify(paymentMethodsRepository).delete(existingMethod);
//         }

//         @Test
//         @DisplayName("Should throw NOT_FOUND when deleting non-existent payment method")
//         void deletePaymentMethod_whenNotFound_shouldThrowResponseStatusException() {
//             // Arrange
//             String nonExistentId = "unknown-id";
//             when(paymentMethodsRepository.findById(nonExistentId)).thenReturn(Optional.empty());

//             // Act
//             ResponseStatusException exception = assertThrows(
//                     ResponseStatusException.class,
//                     () -> paymentMethodsService.deletePaymentMethod(nonExistentId)
//             );

//             // Assert
//             assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
//             assertThat(exception.getReason()).isEqualTo("Whoops! provider not found.");

//             verify(paymentMethodsRepository).findById(nonExistentId);
//             verify(paymentMethodsRepository, never()).delete(any());
//         }
//     }
// }
