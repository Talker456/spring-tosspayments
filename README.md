# Payments Application

This is a sample Spring Boot application designed to demonstrate a basic e-commerce payment flow, focusing on integration with the Toss Payments gateway.

## Technologies Used

*   **Backend**: Spring Boot, Java
*   **Frontend**: Thymeleaf, HTML, CSS, JavaScript
*   **Payment Gateway**: Toss Payments SDK
*   **Build Tool**: Gradle
*   **Database**: H2 Database (in-memory for demonstration)
*   **Security**: Spring Security

## Key Features

*   User Registration and Login
*   Product Listing and Detail View
*   Payment Processing via Toss Payments
*   Payment Success and Failure Handling
*   Payment History View

## Prerequisites

To build and run this application, you need:

*   Java 17 or higher
*   Gradle (usually bundled with the project wrapper)

## Configuration

Sensitive configuration details, such as the Toss Payments Client Key, are managed through `application.yml` and intended to be overridden by environment variables or Spring Profiles in production environments.

For example, the Toss Payments Client Key is configured in `src/main/resources/application.yml` under `toss.apiClientKey`. In production, this value should be supplied via an environment variable (e.g., `TOSS_API_CLIENT_KEY`) or a profile-specific `application-{profile}.yml` file that is not committed to the repository.

## Endpoints

*   `/register`: User registration page
*   `/login`: User login page
*   `/`: Home page
*   `/products`: List of available products
*   `/products/{id}`: Product detail page
*   `/payment/v2`: Payment initiation page (Toss Payments)
*   `/payment/v2/success`: Payment success callback
*   `/payment/v2/fail`: Payment failure callback
*   `/history`: User payment history
