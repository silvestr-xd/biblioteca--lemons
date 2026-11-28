package bo.edu.biblioteca.dto.response;
public record AuthResponse(String access_token, String token_type, long expires_in) {}
