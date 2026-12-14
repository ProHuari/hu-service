package com.huariservice.huariia.controllers;

import com.huariservice.huariia.dto.ExpenseSummaryResponse;
import com.huariservice.huariia.dto.LegislativeBillRequest;
import com.huariservice.huariia.dto.LegislativeBillResponse;
import com.huariservice.huariia.dto.ParliamentarianExpenseRequest;
import com.huariservice.huariia.dto.ParliamentarianExpenseResponse;
import com.huariservice.huariia.dto.ParliamentarianRequest;
import com.huariservice.huariia.dto.ParliamentarianResponse;
import com.huariservice.huariia.dto.TransparencySummaryResponse;
import com.huariservice.huariia.dto.cnpj.ExpenseSupplierAuditResponse;
import com.huariservice.huariia.entities.enums.ParliamentarianChamber;
import com.huariservice.huariia.services.CnpjIntegrationService;
import com.huariservice.huariia.services.PoliticalTransparencyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/transparencia")
@Tag(name = "Political Transparency & Civic Education", description = "Public data on Deputies, Senators, Legislative Bills (PLs), and Parliamentary Expenses (CEAP)")
@RequiredArgsConstructor
public class PoliticalTransparencyController {

    private final PoliticalTransparencyService transparencyService;
    private final CnpjIntegrationService cnpjIntegrationService;

    @GetMapping("/resumo")
    @Operation(summary = "Returns consolidated transparency metrics (parliamentarians, bills, and CEAP totals)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Consolidated transparency summary retrieved successfully")
    })
    public ResponseEntity<TransparencySummaryResponse> getTransparencySummary() {
        return ResponseEntity.ok(transparencyService.getTransparencySummary());
    }

    @PostMapping("/parlamentares")
    @Operation(summary = "Registers a parliamentarian (Deputy or Senator) (ADMIN only)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Parliamentarian created"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<ParliamentarianResponse> createParliamentarian(
            @Valid @RequestBody ParliamentarianRequest request) {
        ParliamentarianResponse response = transparencyService.createParliamentarian(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/parlamentares")
    @Operation(summary = "Lists parliamentarians with pagination and optional filters (chamber, search, state, party)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paginated list of parliamentarians")
    })
    public ResponseEntity<Page<ParliamentarianResponse>> listParliamentarians(
            @RequestParam(required = false) ParliamentarianChamber chamber,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String party,
            @ParameterObject Pageable pageable) {
        return ResponseEntity.ok(transparencyService.listParliamentarians(chamber, search, state, party, pageable));
    }

    @GetMapping("/parlamentares/{id}")
    @Operation(summary = "Finds a parliamentarian by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Parliamentarian found"),
            @ApiResponse(responseCode = "404", description = "Parliamentarian not found")
    })
    public ResponseEntity<ParliamentarianResponse> getParliamentarian(@PathVariable Long id) {
        return ResponseEntity.ok(transparencyService.findParliamentarianById(id));
    }

    @PutMapping("/parlamentares/{id}")
    @Operation(summary = "Updates a parliamentarian by ID (ADMIN only)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Parliamentarian updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "Parliamentarian not found")
    })
    public ResponseEntity<ParliamentarianResponse> updateParliamentarian(
            @PathVariable Long id,
            @Valid @RequestBody ParliamentarianRequest request) {
        return ResponseEntity.ok(transparencyService.updateParliamentarian(id, request));
    }

    @DeleteMapping("/parlamentares/{id}")
    @Operation(summary = "Deletes (soft-delete) a parliamentarian by ID (ADMIN only)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Parliamentarian deleted"),
            @ApiResponse(responseCode = "404", description = "Parliamentarian not found")
    })
    public ResponseEntity<Void> deleteParliamentarian(@PathVariable Long id) {
        transparencyService.deleteParliamentarian(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/projetos-lei")
    @Operation(summary = "Registers a Legislative Bill (Projeto de Lei) (ADMIN only)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Legislative bill created"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "409", description = "Bill code already exists")
    })
    public ResponseEntity<LegislativeBillResponse> createBill(
            @Valid @RequestBody LegislativeBillRequest request) {
        LegislativeBillResponse response = transparencyService.createBill(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/projetos-lei")
    @Operation(summary = "Lists Legislative Bills with pagination (optional keyword search parameter q)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paginated list of legislative bills")
    })
    public ResponseEntity<Page<LegislativeBillResponse>> listBills(
            @RequestParam(required = false) String q,
            @ParameterObject Pageable pageable) {
        return ResponseEntity.ok(transparencyService.listBills(q, pageable));
    }

    @GetMapping("/projetos-lei/{id}")
    @Operation(summary = "Finds a Legislative Bill by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Legislative bill found"),
            @ApiResponse(responseCode = "404", description = "Legislative bill not found")
    })
    public ResponseEntity<LegislativeBillResponse> getBill(@PathVariable Long id) {
        return ResponseEntity.ok(transparencyService.findBillById(id));
    }

    @PutMapping("/projetos-lei/{id}")
    @Operation(summary = "Updates a Legislative Bill by ID (ADMIN only)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Legislative bill updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "404", description = "Legislative bill or author not found"),
            @ApiResponse(responseCode = "409", description = "Bill code already exists")
    })
    public ResponseEntity<LegislativeBillResponse> updateBill(
            @PathVariable Long id,
            @Valid @RequestBody LegislativeBillRequest request) {
        return ResponseEntity.ok(transparencyService.updateBill(id, request));
    }

    @DeleteMapping("/projetos-lei/{id}")
    @Operation(summary = "Deletes (soft-delete) a Legislative Bill by ID (ADMIN only)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Legislative bill deleted"),
            @ApiResponse(responseCode = "404", description = "Legislative bill not found")
    })
    public ResponseEntity<Void> deleteBill(@PathVariable Long id) {
        transparencyService.deleteBill(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/despesas")
    @Operation(summary = "Records a parliamentary expense (CEAP) (ADMIN only)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Expense recorded"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "404", description = "Parliamentarian not found")
    })
    public ResponseEntity<ParliamentarianExpenseResponse> createExpense(
            @Valid @RequestBody ParliamentarianExpenseRequest request) {
        ParliamentarianExpenseResponse response = transparencyService.createExpense(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/despesas")
    @Operation(summary = "Lists parliamentary expenses with pagination (optional filter by parlamentar-id)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paginated list of parliamentary expenses")
    })
    public ResponseEntity<Page<ParliamentarianExpenseResponse>> listExpenses(
            @RequestParam(name = "parlamentar-id", required = false) Long parliamentarianId,
            @ParameterObject Pageable pageable) {
        return ResponseEntity.ok(transparencyService.listExpenses(parliamentarianId, pageable));
    }

    @GetMapping("/despesas/resumo")
    @Operation(summary = "Returns aggregated CEAP expense analytics (total spent, ranking by parliamentarian, distribution by category and state)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Aggregated expense summary retrieved successfully")
    })
    public ResponseEntity<ExpenseSummaryResponse> getExpenseSummary() {
        return ResponseEntity.ok(transparencyService.getExpenseSummary());
    }

    @GetMapping("/despesas/{id}")
    @Operation(summary = "Finds a parliamentary expense by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expense found"),
            @ApiResponse(responseCode = "404", description = "Expense not found")
    })
    public ResponseEntity<ParliamentarianExpenseResponse> getExpense(@PathVariable Long id) {
        return ResponseEntity.ok(transparencyService.findExpenseById(id));
    }

    @GetMapping("/despesas/{id}/fornecedor")
    @Operation(summary = "Audits supplier company data, corporate structure, and transparency alerts for a parliamentary expense (CEAP)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Supplier audit retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Expense not found")
    })
    public ResponseEntity<ExpenseSupplierAuditResponse> auditExpenseSupplier(
            @PathVariable Long id,
            @RequestParam(name = "cnpj", required = false) String cnpjParam) {
        ParliamentarianExpenseResponse expense = transparencyService.findExpenseById(id);
        return ResponseEntity.ok(cnpjIntegrationService.auditExpenseSupplier(expense, cnpjParam));
    }

    @PutMapping("/despesas/{id}")
    @Operation(summary = "Updates a parliamentary expense by ID (ADMIN only)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expense updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "Expense or parliamentarian not found")
    })
    public ResponseEntity<ParliamentarianExpenseResponse> updateExpense(
            @PathVariable Long id,
            @Valid @RequestBody ParliamentarianExpenseRequest request) {
        return ResponseEntity.ok(transparencyService.updateExpense(id, request));
    }

    @DeleteMapping("/despesas/{id}")
    @Operation(summary = "Deletes (soft-delete) a parliamentary expense by ID (ADMIN only)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Expense deleted"),
            @ApiResponse(responseCode = "404", description = "Expense not found")
    })
    public ResponseEntity<Void> deleteExpense(@PathVariable Long id) {
        transparencyService.deleteExpense(id);
        return ResponseEntity.noContent().build();
    }
}
