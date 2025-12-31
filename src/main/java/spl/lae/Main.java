package spl.lae;
import java.io.IOException;
import java.text.ParseException;

import parser.*;

public class Main {
    public static void main(String[] args) throws IOException {
        if (args.length != 3) {
            System.err.println("Usage: java Main <input_file> <output_file> <num_threads>");
            System.exit(1);
        }
        
        String inputFile = args[0];
        String outputFile = args[1];
        int numThreads = Integer.parseInt(args[2]);
        
        try {
            // Parse input JSON
            InputParser parser = new InputParser();
            ComputationNode root = parser.parse(inputFile);
            
            // Create LAE and run computation
            LinearAlgebraEngine lae = new LinearAlgebraEngine(numThreads);
            ComputationNode result = lae.run(root);
            
            // Write output
            OutputWriter.write(result.getMatrix(), outputFile);
            
            // Print worker report
            System.out.println(lae.getWorkerReport());
            
        } catch (ParseException e) {
            OutputWriter.write("Parse error: " + e.getMessage(), outputFile);
            System.err.println("Parse error: " + e.getMessage());
        } catch (Exception e) {
            OutputWriter.write("Error: " + e.getMessage(), outputFile);
            System.err.println("Error: " + e.getMessage());
        }
    }
}