package pk.aj.pasir_adamczyk_jakub.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class BalanceDto {

    private double totalIncome;
    private double totalExpense;
    private double balance;
}
