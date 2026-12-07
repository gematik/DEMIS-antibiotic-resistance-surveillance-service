<div style="text-align:right"><img src="https://raw.githubusercontent.com/gematik/gematik.github.io/master/Gematik_Logo_Flag_With_Background.png" width="250" height="47" alt="gematik GmbH Logo"/> <br/> </div> <br/> 

# Release notes Antibiotic-Resistance-Surveillance-Service

## Release 2.0.0
- Added multi-plattform support

## Release 1.8.0
- remove unexpected extensions (including referenced orphaned resources) from bundle
- Added batchId to log messages in NotificationService
- Updated minor/patch versions of dependencies
- updated spring-parent to 4.1.20
- updated docker base image to gematik1/osadl-alpine-openjdk25-jre:1.1.4

## Release 1.7.1
- Updated minor/patch versions of dependencies
- bug in sentinel type detection fixed

## Release 1.7.0
- Updated minor/patch versions of dependencies
- sentinels
- Return HTTP status 422 instead of 502 when the pseudonyms belong to different patients

## Release 1.6.1
- updated spring-parent to 4.1.7
- updated docker base image to gematik1/osadl-alpine-openjdk25-jre:1.0.8
- added VEX documents to repository
- Updated minor/patch versions of dependencies
- hardened connection to rabbitmq during roling update and unavailability of service

## Release 1.6.0
- replaced pod anti-affinity with topology spread constraints for pod distribution
- arranged jvm options
- fixed handling of falsy custom environment variables (false, 0) in helm chart

## Release 1.5.0
- added automatic API doc generation
- added a circuit breaker to RabbitMQ listener to handle database downtime
- converted to multi-maven-project
- Added purger module to delete old batch results from database
- updated spring-parent to 4.0.5

## Release 1.4.1
- arranged jvm options and resource limits
- optimized custom environment variables handling in helm chart
- updated docker base image to gematik1/osadl-alpine-openjdk25-jre:1.0.5
- added retry mechanism to batch message processing
- batch processing: handle different error types in error message
- detailed results of batch processing can be retrieved compressed as gzip via HTTP header Accept-Encoding
- activate tracing for rabbitmq listener

## Release 1.4.0 
- updated base-image and updated from java 21 to java 25
- removed featureFlag FEATURE_FLAG_SURVEILLANCE_PSEUDONYM_SERVICE_ENABLED
- new endpoint to get batch result (statistics)
- new endpoint to download detailed batch result as csv file
- set rabbit listener prefetch to 1
- add batchId as meta tag to notification
- support for new routing headers added
- batch message encryption
- upgraded to spring boot 4
- Added secret mapping for seperate rabbitmq user, password and vhost

## Release 1.3.0
- Removed istio helm chart
- added async processing of bulk uploads from secure messaging queue
- removed featureflag FEATURE_FLAG_NEW_API_ENDPOINTS
- removed profile and changed to featureflag
- removed featureFlag FEATURE_FLAG_ARS_VALIDATION_ENABLED
- added processing for batch closing from control queue
- results of batch processing are persisted  

## Release 1.2.4
- Adjust requested resources 
- updated spring-parent to 2.14.20

## Release 1.2.3
- error id in operation-outcome moved from location to diagnostics (FEATURE_FLAG_MOVE_ERROR_ID_TO_DIAGNOSTICS)
- accepts also fhir specific content types like "application/fhir+json"
- Sentinel related data is removed from the bundle

## Release 1.2.2
- Errors thrown by surveillance pseudonym service will lead to a 422 status code response

## Release 1.2.1
- Add default feature flag FEATURE_FLAG_ARS_VALIDATION_ENABLED to values.yaml
- Update spring-parent to 2.12.12
- Add feature flag FEATURE_FLAG_NEW_API_ENDPOINTS for header propagation of x-fhir-api-version and fhirProfile to validation-service
- Surveillance-pseudonym-service is called to determine new pseudonym (FF surveillance_pseudonym_service_enabled)
- Add new versioned API endpoints

## Release 1.2.0
- Updated Readme license disclaimer
- Removed ncapi apikey

## Release 1.1.0
- Remove cpu limits from helm chart
- Setting new timeouts and retries in helm chart
- Update spring-parent to 2.11.2

## Release 1.0.0
- Initial Project setup
- Add OSPO-Guidelines 
- Pseudonymization is currently performed by using a fixed pseudonym (10101010-1010-1010-1010-101010101010) and system "https://demis.rki.de/fhir/sid/SurveillancePatientPseudonymPeriod"
- The service contacts the Context Enrichment Service to set the Provenance resource in the bundle