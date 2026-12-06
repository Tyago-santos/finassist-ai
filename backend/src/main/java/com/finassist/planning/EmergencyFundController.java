package com.finassist.planning;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/emergency-fund")
@Tag(name = "Reserva de emergência", description = "Cálculo e acompanhamento da reserva")
public class EmergencyFundController {

    private final EmergencyFundService emergencyFundService;

    public EmergencyFundController(EmergencyFundService emergencyFundService) {
        this.emergencyFundService = emergencyFundService;
    }

    @GetMapping
    public EmergencyFundResponse get() {
        return emergencyFundService.get();
    }

    @PutMapping
    public EmergencyFundResponse update(@Valid @RequestBody EmergencyFundRequest request) {
        return emergencyFundService.update(request);
    }
}
