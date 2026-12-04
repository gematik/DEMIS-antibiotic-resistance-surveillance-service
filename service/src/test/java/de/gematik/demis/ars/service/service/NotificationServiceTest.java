package de.gematik.demis.ars.service.service;

/*-
 * #%L
 * Antibiotic-Resistance-Surveillance-Service
 * %%
 * Copyright (C) 2025 - 2026 gematik GmbH
 * %%
 * Licensed under the EUPL, Version 1.2 or - as soon they will be approved by the
 * European Commission – subsequent versions of the EUPL (the "Licence").
 * You may not use this work except in compliance with the Licence.
 *
 * You find a copy of the Licence in the "Licence" file or at
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the Licence is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either expressed or implied.
 * In case of changes by gematik find details in the "Readme" file.
 *
 * See the Licence for the specific language governing permissions and limitations under the Licence.
 *
 * *******
 *
 * For additional notes and disclaimer from gematik and in case of changes by gematik,
 * find details in the "Readme" file.
 * #L%
 */

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import de.gematik.demis.ars.service.service.contextenrichment.ContextEnrichmentService;
import de.gematik.demis.ars.service.service.fhir.FhirParser;
import de.gematik.demis.ars.service.service.fhir.NotificationEnrichmentService;
import de.gematik.demis.ars.service.service.fhir.NotificationReader;
import de.gematik.demis.ars.service.service.fss.FssService;
import de.gematik.demis.ars.service.service.pseudonymisation.PseudonymisationService;
import de.gematik.demis.ars.service.service.sentinel.SentinelService;
import de.gematik.demis.ars.service.service.validation.NotificationValidationService;
import de.gematik.demis.ars.service.utils.LogListener;
import de.gematik.demis.ars.service.utils.TestUtils;
import de.gematik.demis.fhirparserlibrary.MessageType;
import de.gematik.demis.service.base.fhir.cleanup.ExtensionCleanupService;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.OperationOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

  private static final UUID BATCH_ID = UUID.randomUUID();
  private static final String VALID_ARS_NOTIFICATION_DEVICE_NAME = "MediCore";

  private final TestUtils testUtil = new TestUtils();
  private final NotificationContext context =
      NotificationContext.fromHttpRequest(new HttpHeaders());

  @Mock private NotificationValidationService validationService;
  @Mock private FhirParser fhirParser;
  @Mock private ExtensionCleanupService extensionCleanupService;
  @Mock private NotificationReader notificationReader;
  @Mock private NotificationEnrichmentService notificationEnrichmentService;
  @Mock private ContextEnrichmentService contextEnrichmentService;
  @Mock private PseudonymisationService pseudonymisationService;
  @Mock private SentinelService sentinelService;
  @Mock private FssService fssService;
  @Captor private ArgumentCaptor<String> uuidCaptor;
  @Captor private ArgumentCaptor<Bundle> bundleCaptor;
  @InjectMocks private NotificationService underTest;

  static Stream<Arguments> logContexts() {
    return Stream.of(
        Arguments.of(NotificationContext.fromHttpRequest(new HttpHeaders()), "N/A"),
        Arguments.of(
            NotificationContext.fromMessageQueue(new HashMap<>(), BATCH_ID), BATCH_ID.toString()));
  }

  @Test
  void shouldAddOperationOutcomeCorrectly() {
    when(validationService.validateFhir(any(), any(), any()))
        .thenReturn(testUtil.generateOutcome(1, 0, 0, 0));
    when(fhirParser.parseBundleFromNotification(any(), any()))
        .thenReturn(testUtil.getDefaultBundle());
    doNothing().when(contextEnrichmentService).enrichBundleWithContextInformation(any(), any());
    doNothing().when(pseudonymisationService).replacePatientIdentifier(any());
    doNothing().when(sentinelService).removeSentinelData(any());
    doNothing().when(fssService).sendNotificationToFss(any());

    NotificationProcessingResult output = underTest.process("test", MessageType.JSON, "", context);

    assertNotNull(output);
    OperationOutcome operationOutcome = output.validationOutcome();
    assertEquals(
        OperationOutcome.IssueSeverity.INFORMATION,
        operationOutcome.getIssue().getFirst().getSeverity());
    verify(contextEnrichmentService, times(1)).enrichBundleWithContextInformation(any(), any());
    verify(pseudonymisationService, times(1)).replacePatientIdentifier(any());
    verify(sentinelService, times(1)).removeSentinelData(any());
    verify(fssService, times(1)).sendNotificationToFss(any());
  }

  @Test
  void shouldAddNewNotificationIdCorrectly() {
    when(validationService.validateFhir(any(), any(), any()))
        .thenReturn(testUtil.generateOutcome(1, 0, 0, 0));
    when(fhirParser.parseBundleFromNotification(any(), any()))
        .thenReturn(testUtil.getDefaultBundle());
    doNothing()
        .when(notificationEnrichmentService)
        .updateBundle(bundleCaptor.capture(), uuidCaptor.capture(), any());
    doNothing().when(sentinelService).removeSentinelData(any());

    NotificationProcessingResult output = underTest.process("test", MessageType.JSON, "", context);

    assertNotNull(output);
    assertThat(output.notificationId()).isEqualTo(uuidCaptor.getValue());
  }

  @Test
  void shouldAddSpecimenIdCorrectly() {
    when(validationService.validateFhir(any(), any(), any()))
        .thenReturn(testUtil.generateOutcome(1, 0, 0, 0));
    when(fhirParser.parseBundleFromNotification(any(), any()))
        .thenReturn(testUtil.getDefaultBundle());
    when(notificationReader.getSpecimenAccessionIdentifier(any()))
        .thenReturn(List.of(new Identifier().setValue("specimenId")));
    doNothing().when(sentinelService).removeSentinelData(any());

    NotificationProcessingResult output = underTest.process("test", MessageType.JSON, "", context);

    assertNotNull(output);
    assertThat(output.specimenIdentifiers()).hasSize(1);
    assertThat(output.specimenIdentifiers().stream().map(Identifier::getValue))
        .containsExactly("specimenId");
  }

  @Test
  void shouldAddSpecimenIdsCorrectly() {
    when(validationService.validateFhir(any(), any(), any()))
        .thenReturn(testUtil.generateOutcome(1, 0, 0, 0));
    when(fhirParser.parseBundleFromNotification(any(), any()))
        .thenReturn(testUtil.getDefaultBundle());
    when(notificationReader.getSpecimenAccessionIdentifier(any()))
        .thenReturn(
            List.of(
                new Identifier().setValue("specimenId"), new Identifier().setValue("specimenId2")));
    doNothing().when(sentinelService).removeSentinelData(any());

    NotificationProcessingResult output = underTest.process("test", MessageType.JSON, "", context);

    assertNotNull(output);
    assertThat(output.specimenIdentifiers()).hasSize(2);
    assertThat(output.specimenIdentifiers().stream().map(Identifier::getValue))
        .containsExactly("specimenId", "specimenId2");
  }

  @Test
  void shouldCallSentinelServiceBeforeFssService() {
    final Bundle bundle = testUtil.getDefaultBundle();
    when(validationService.validateFhir(any(), any(), any()))
        .thenReturn(testUtil.generateOutcome(1, 0, 0, 0));
    when(fhirParser.parseBundleFromNotification(any(), any())).thenReturn(bundle);
    InOrder inOrder = inOrder(fssService, sentinelService);

    underTest.process("test", MessageType.JSON, "", context);

    inOrder.verify(sentinelService).removeSentinelData(same(bundle));
    inOrder.verify(fssService).sendNotificationToFss(same(bundle));
  }

  @Test
  void shouldCleanupExtensionsBeforeAnyOtherBundleManipulationAndKeepSameBundleInstance() {
    final OperationOutcome outcome = testUtil.generateOutcome(1, 0, 0, 0);
    final Bundle bundle = testUtil.getDefaultBundle();
    when(validationService.validateFhir(any(), any(), any())).thenReturn(outcome);
    when(fhirParser.parseBundleFromNotification(any(), any())).thenReturn(bundle);
    // at the moment of the cleanup call, no other service may have touched the bundle yet
    doAnswer(
            invocation -> {
              verifyNoInteractions(
                  pseudonymisationService,
                  sentinelService,
                  contextEnrichmentService,
                  notificationReader,
                  notificationEnrichmentService,
                  fssService);
              return null;
            })
        .when(extensionCleanupService)
        .cleanupUnexpectedExtensions(same(bundle), same(outcome));

    underTest.setFeatureFlagDeleteUnexpectedExtensionsEnabled(true);
    NotificationProcessingResult output = underTest.process("test", MessageType.JSON, "", context);

    verify(extensionCleanupService).cleanupUnexpectedExtensions(same(bundle), same(outcome));
    verify(fssService).sendNotificationToFss(same(bundle));
    assertThat(output.bundle()).isSameAs(bundle);
    assertThat(output.validationOutcome()).isSameAs(outcome);
  }

  @Test
  void shouldDoNotDeleteUnexpectedExtensionsIfFFisFalse() {
    final OperationOutcome outcome = testUtil.generateOutcome(1, 0, 0, 0);
    final Bundle bundle = testUtil.getDefaultBundle();
    when(validationService.validateFhir(any(), any(), any())).thenReturn(outcome);
    when(fhirParser.parseBundleFromNotification(any(), any())).thenReturn(bundle);

    underTest.setFeatureFlagDeleteUnexpectedExtensionsEnabled(false);
    underTest.process("test", MessageType.JSON, "", context);

    Mockito.verifyNoInteractions(extensionCleanupService);
  }

  @ParameterizedTest
  @MethodSource("logContexts")
  void shouldLogInfos(NotificationContext context, String expectedBatchId) {
    final var logAppender = LogListener.listenToLog(NotificationService.class.getName());
    when(fhirParser.parseBundleFromNotification(any(), any()))
        .thenReturn(testUtil.getDefaultBundle());

    NotificationProcessingResult result = underTest.process("test", MessageType.JSON, "", context);

    assertThat(logAppender.list)
        .anySatisfy(
            event -> {
              assertThat(event.getLevel()).isEqualTo(Level.INFO);
              assertThat(event.getFormattedMessage())
                  .startsWith("Notification:")
                  .contains("bundleId=" + result.notificationId())
                  .contains("batchId=" + expectedBatchId)
                  .contains("sender=<placeholder>")
                  .contains("primarySystem=" + VALID_ARS_NOTIFICATION_DEVICE_NAME)
                  .contains("type=ARS");
            });
  }
}
