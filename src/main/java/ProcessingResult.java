import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ProcessingResult {

    public record compiledResults(
            List<Row> passedRows,
            List<Row> failedRows
    ){}

    public compiledResults processResult(FileValidator.completedEntries entries){
        List<Row> passedRows = new ArrayList<>();
        List<Row> failedRows = new ArrayList<>();

        for (Entry entry:entries.validEntries()){
            for(Row row:entry.getRows()){
                row.roundBalance();
                if (row.getValidity()){
                    passedRows.add(row);
                }
                else {
                    failedRows.add(row);
                }
            }
        }
        return new compiledResults(passedRows, failedRows);

    }


}
