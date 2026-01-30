package bootcamp.micro.transaction_service.client.dto;

public record CustomerExternalResponse(
        String id,
        String name,
        String type) {}