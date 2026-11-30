import java.nio.file.Path;
import java.util.List;

public class Main {
    public static void main(String[] args){
        InputParser parser = new InputParser();

        String dir = parser.getUserInput();
        FileSearcher searcher = new FileSearcher(dir);
        FileValidator validator = new FileValidator();
        ProcessingResult processor = new ProcessingResult();
        OutputWriter writer = new OutputWriter();

        List<Path> files = searcher.findCsvFiles();
        FileValidator.completedEntries entries = validator.readCsvFiles(files);

        ProcessingResult.compiledResults results = processor.processResult(entries);
        writer.validateDirectories(Path.of("output"));

        writer.writeCSVFiles(results,
                Path.of("output/passed"),
                Path.of("output/failed")
                );
        writer.writeInvalidFilesCSV(entries.invalidEntries(), Path.of("output/invalid"));
        writer.writeSummaryReport(entries,results, Path.of("output/summary"));
        System.out.println("Reports have been generated! Check your output folder in the project directory for reports.");

    }
}
