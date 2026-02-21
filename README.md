# Concurrent Matrix Tree

## Overview
Concurrent Matrix Tree is a Java-based project designed to perform efficient linear algebra computations on computation trees. The project leverages multithreading to optimize matrix operations such as addition, multiplication, negation, and transposition.

## Features
- **Thread-Safe Matrix Operations**: Supports concurrent operations on shared matrices and vectors.
- **Custom Thread Pool**: Implements a `TiredExecutor` to manage threads based on their fatigue levels.
- **JSON Input/Output**: Parses computation trees from JSON files and writes results back to JSON.
- **Scalable Design**: Designed to handle large matrices and complex computation trees efficiently.

## Project Structure
```
SPL-assignment2/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   ├── memory/          # SharedMatrix and SharedVector classes
│   │   │   ├── parser/          # InputParser and OutputWriter classes
│   │   │   ├── scheduling/      # TiredExecutor and TiredThread classes
│   │   │   └── spl/lae/         # LinearAlgebraEngine and Main classes
│   └── test/                    # Unit tests for all components
├── pom.xml                      # Maven configuration file
└── README.md                    # Project documentation
```

## Getting Started

### Prerequisites
- Java 8 or higher
- Maven

### Installation
1. Clone the repository:
   ```bash
   git clone https://github.com/maayan-abebe-campino/Concurrent-Matrix-Tree.git
   ```
2. Navigate to the project directory:
   ```bash
   cd Concurrent-Matrix-Tree
   ```
3. Build the project using Maven:
   ```bash
   mvn clean install
   ```

### Usage
1. Run the application:
   ```bash
   java -cp target/SPL-assignment2-1.0-SNAPSHOT.jar spl.lae.Main <num_threads> <input_file> <output_file>
   ```
   - `<num_threads>`: Number of threads to use.
   - `<input_file>`: Path to the input JSON file.
   - `<output_file>`: Path to the output JSON file.

2. Example:
   ```bash
   java -cp target/SPL-assignment2-1.0-SNAPSHOT.jar spl.lae.Main 4 input.json output.json
   ```

### Input Format
The input JSON file should define a computation tree. Example:
```json
{
  "operator": "*",
  "operands": [
    {
      "operator": "+",
      "operands": [
        [[1, 2], [3, 4]],
        [[5, 6], [7, 8]]
      ]
    },
    [[1, 0], [0, 1]]
  ]
}
```

### Output Format
The output JSON file will contain the resulting matrix. Example:
```json
{
  "result": [[12, 16], [28, 40]]
}
```

## Testing
Run the unit tests using Maven:
```bash
mvn test
```

## Contributing
Contributions are welcome! Please fork the repository and submit a pull request.

## License
This project is licensed under the MIT License. See the LICENSE file for details.

## Author
Maayan Abebe Campino