/**
 * Entry point for the Linear Algebra Engine application.
 * This class parses input files, runs computations, and writes results to output files.
 *
 * <p>Invariants:
 * - The application requires exactly three command-line arguments.
 * - The input file must exist and be readable.
 *
 * <p>Implementation Details:
 * - Uses the LinearAlgebraEngine to process computation trees.
 * - Handles exceptions to ensure proper error reporting and cleanup.
 */
package spl.lae;
import java.io.IOException;
import java.text.ParseException;

import parser.ComputationNode;
import parser.InputParser;
import parser.OutputWriter;

public class Main {
    public static void main(String[] args) throws IOException {
        if (args.length != 3) {
            System.err.println("Usage: java Main <num_threads> <input_file> <output_file>");
            System.exit(1);
        }
        
        int numThreads = Integer.parseInt(args[0]);
        String inputFile = args[1];
        String outputFile = args[2];
        
        LinearAlgebraEngine lae = null; 

        try {
            // Parse input JSON
            InputParser parser = new InputParser();
            ComputationNode root = parser.parse(inputFile);
            
            // Create LAE and run computation
            lae = new LinearAlgebraEngine(numThreads);
            ComputationNode result = lae.run(root);
            
            // Write output
            OutputWriter.write(result.getMatrix(), outputFile);
            
        } catch (ParseException e) {
            OutputWriter.write("Parse error: " + e.getMessage(), outputFile);
            System.err.println("Parse error: " + e.getMessage());
        } catch (Exception e) {
            OutputWriter.write(e.getMessage(), outputFile);
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
        finally {
            if (lae != null) {
                // Print worker report
                System.out.println(lae.getWorkerReport());
            }
        }
    }
}