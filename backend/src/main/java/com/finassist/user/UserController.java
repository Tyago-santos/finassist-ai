package com.finassist.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Usuários", description = "Perfil e preferências do usuário autenticado")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    @Operation(summary = "Retorna o perfil do usuário autenticado")
    public UserResponse me() {
        return userService.me();
    }

    @PutMapping("/me")
    @Operation(summary = "Atualiza perfil e preferências")
    public UserResponse update(@Valid @RequestBody UpdateProfileRequest request) {
        return userService.update(request);
    }

    @DeleteMapping("/me")
    @Operation(summary = "Exclui logicamente a conta e anonimiza os dados de identificação")
    public ResponseEntity<Void> delete() {
        userService.deleteAccount();
        return ResponseEntity.noContent().build();
    }
}
