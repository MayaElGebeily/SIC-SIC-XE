package com.mycompany.sic;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 *
 * @author Maya
 */
public class SIC {

    public static void main(String[] args) throws FileNotFoundException, IOException {
        int lineCount = 0, symbolCount = 0, currentLine = 0, columnIndex = 0, symbolIndex = 0, tempValue;
        String currentToken, operand, programStart, baseAddress = "";
        converter.initialize();
        File inputFile = new File("inSICXE.txt"); 
        try (Scanner fileScanner = new Scanner(inputFile)) {
            while (fileScanner.hasNextLine()) {
                lineCount++;
                fileScanner.nextLine();
            }
        }
        Scanner fileScanner = new Scanner(inputFile);
        String[] sourceLines = new String[lineCount];
        String[][] parsedTokens = new String[lineCount][3]; 
        String[][] symbolTable = new String[lineCount][2];
        String[] objectCode = new String[lineCount];
        String[] references = new String[lineCount];
        int[][] instructionFlags = new int[lineCount][6];
        for (int[] row : instructionFlags) {
            Arrays.fill(row, 0);   
        }
        int[] instructionFormat = new int[lineCount];
        Arrays.fill(instructionFormat, 0);
        int[] addressCounter = new int[lineCount];
        
        for (currentLine = 0; currentLine < lineCount; currentLine++) {
            sourceLines[currentLine] = fileScanner.nextLine();
            Scanner tokenScanner = new Scanner(sourceLines[currentLine]);  
            while (tokenScanner.hasNext()) {
                parsedTokens[currentLine][columnIndex] = tokenScanner.next();
                columnIndex++;
            }
            columnIndex = 0;
        }
        fileScanner.close();
        
        programStart = parsedTokens[0][2];
        addressCounter[0] = Integer.parseInt(programStart, 16); 
        addressCounter[1] = addressCounter[0];

      
        for (currentLine = 1; currentLine < lineCount; currentLine++) {    
            if (parsedTokens[currentLine][2] == null && parsedTokens[currentLine][1] != null) { //no label
                parsedTokens[currentLine][2] = parsedTokens[currentLine][1];
                parsedTokens[currentLine][1] = parsedTokens[currentLine][0];
                parsedTokens[currentLine][0] = ";";
            } else if (parsedTokens[currentLine][1] == null) { 
                parsedTokens[currentLine][1] = parsedTokens[currentLine][0];
                parsedTokens[currentLine][0] = ";";
                parsedTokens[currentLine][2] = ";";
            }
        }

        for (currentLine = 1; currentLine < lineCount; currentLine++) {
            if ("+".equals(Character.toString(parsedTokens[currentLine][1].charAt(0)))) {                     
                instructionFormat[currentLine] = 4;
                for (columnIndex = 0; columnIndex < 59; columnIndex++) {
                    if (parsedTokens[currentLine][1].substring(1).equals(converter.OPTAB[columnIndex][0])) {       
                        objectCode[currentLine] = converter.OPTAB[columnIndex][2];
                        break;
                    }
                }
                continue;
            }
            for (columnIndex = 0; columnIndex < 59; columnIndex++) {
                if (parsedTokens[currentLine][1].equals(converter.OPTAB[columnIndex][0])) {      
                    objectCode[currentLine] = converter.OPTAB[columnIndex][2];
                    instructionFormat[currentLine] = Integer.parseInt(converter.OPTAB[columnIndex][1]);
                    break;
                }
            }
        }

        // Calculate addresses
        for (currentLine = 1; currentLine < lineCount; currentLine++) {
            currentToken = parsedTokens[currentLine][1];
            if (currentLine < lineCount - 1) {
                switch (currentToken) {
                    case "RESB":
                        tempValue = Integer.parseInt(parsedTokens[currentLine][2]);
                        addressCounter[currentLine + 1] = addressCounter[currentLine] + (tempValue);
                        break;
                    case "RESW":
                        tempValue = Integer.parseInt(parsedTokens[currentLine][2]);
                        addressCounter[currentLine + 1] = addressCounter[currentLine] + (tempValue * 3);
                        break;
                    case "BYTE":                         
                        operand = parsedTokens[currentLine][2];
                        if (operand.charAt(0) == 'C') {
                            addressCounter[currentLine + 1] = addressCounter[currentLine] + (operand.length() - 3);
                        } else {
                            addressCounter[currentLine + 1] = addressCounter[currentLine] + ((operand.length() - 3) / 2);
                        }
                        break;
                    default:
                        addressCounter[currentLine + 1] = addressCounter[currentLine] + instructionFormat[currentLine];
                }
            }
        }


        columnIndex = 0;
        for (currentLine = 1; currentLine < lineCount; currentLine++) {
            if ("EQU".equals(parsedTokens[currentLine][1])) {
                symbolTable[columnIndex][0] = parsedTokens[currentLine][0];
                if ("#".equals(Character.toString(parsedTokens[currentLine][2].charAt(0)))) {
                    symbolTable[columnIndex][1] = Integer.toHexString(Integer.parseInt(parsedTokens[currentLine][2].substring(1)));
                    addressCounter[currentLine] = Integer.parseInt(parsedTokens[currentLine][2].substring(1));
                } else if ("*".equals(parsedTokens[currentLine][2])) {
                    symbolTable[columnIndex][1] = Integer.toHexString(addressCounter[currentLine]);
                } else if (isNumeric(parsedTokens[currentLine][2])) {
                    symbolTable[columnIndex][1] = Integer.toHexString(Integer.parseInt(parsedTokens[currentLine][2]));   
                    addressCounter[currentLine] = Integer.parseInt(parsedTokens[currentLine][2]);
                } else { //revise
                    for (symbolIndex = 0; symbolIndex < columnIndex; symbolIndex++) {
                        if (symbolTable[symbolIndex][0].equalsIgnoreCase(parsedTokens[currentLine][2])) {
                            symbolTable[columnIndex][1] = symbolTable[symbolIndex][1];
                            addressCounter[currentLine] = Integer.parseInt(symbolTable[symbolIndex][1], 16);
                        }
                    }
                }
                columnIndex++;
            } else if (!";".equals(parsedTokens[currentLine][0])) {
                symbolTable[columnIndex][0] = parsedTokens[currentLine][0];
                symbolTable[columnIndex][1] = Integer.toHexString(addressCounter[currentLine]);
                columnIndex++;
            }
            symbolCount = columnIndex;             
        }

        String programLength = Integer.toHexString(addressCounter[lineCount - 1] - addressCounter[0]);


        for (currentLine = 0; currentLine < lineCount; currentLine++) {
            references[currentLine] = parsedTokens[currentLine][2];             
        }


        for (currentLine = 1; currentLine < lineCount - 1; currentLine++) {
            if (instructionFormat[currentLine] == 4) {
                instructionFlags[currentLine][5] = 1;   
            }
            if ("#".equals(Character.toString(parsedTokens[currentLine][2].charAt(0)))) {
                instructionFlags[currentLine][1] = 1;
                references[currentLine] = references[currentLine].substring(1);
            } else if ("@".equals(Character.toString(parsedTokens[currentLine][2].charAt(0)))) { 
                instructionFlags[currentLine][0] = 1;                                                          
                references[currentLine] = references[currentLine].substring(1);
            } else if ((instructionFormat[currentLine] == 3 || instructionFormat[currentLine] == 4) && !parsedTokens[currentLine][1].equals("RSUB")) {
                instructionFlags[currentLine][0] = 1;
                instructionFlags[currentLine][1] = 1;
            }
            if ((instructionFormat[currentLine] == 3 || instructionFormat[currentLine] == 4) && 
                "X".equals(Character.toString(parsedTokens[currentLine][2].charAt(parsedTokens[currentLine][2].length() - 1))) && 
                references[currentLine].length() > 1 && 
                ",".equals(Character.toString(parsedTokens[currentLine][2].charAt(parsedTokens[currentLine][2].length() - 2)))) {
                instructionFlags[currentLine][2] = 1;
                references[currentLine] = references[currentLine].substring(0, references[currentLine].length() - 2);     
            }
        }

        // Process formats and generate object code
        processFormatsAndGenerateObjectCode(lineCount, instructionFormat, parsedTokens, symbolCount, symbolTable, 
            addressCounter, baseAddress, objectCode, references, instructionFlags);

       
        printAssemblyListing(lineCount, addressCounter, parsedTokens, objectCode, instructionFlags);
        System.out.println("\nlength =" + programLength.toUpperCase() + "\n\n");
        printSymbolTable(symbolCount, symbolTable);
        
        // Generate object program
        generateObjectProgram(lineCount, parsedTokens, programStart, programLength, addressCounter, objectCode, instructionFormat);
    }

    private static void processFormatsAndGenerateObjectCode(int lineCount, int[] instructionFormat, String[][] parsedTokens,
            int symbolCount, String[][] symbolTable, int[] addressCounter, String baseAddress, 
            String[] objectCode, String[] references, int[][] instructionFlags) {
        
        for (int currentLine = 1; currentLine < lineCount - 1; currentLine++) {
            switch (instructionFormat[currentLine]) {
                case 1:
                    break;            
                case 2:
                    processFormat2Instruction(parsedTokens[currentLine][2], objectCode, currentLine);
                    break;
                case 3:
                    processFormat3Instruction(currentLine, instructionFlags, references, symbolTable, symbolCount, 
                        addressCounter, parsedTokens, baseAddress, objectCode);
                    break;
                case 4:
                    processFormat4Instruction(currentLine, parsedTokens, references, symbolTable, symbolCount, objectCode);
                    break;
                default:
                    break;
            }
        }
        processSpecialCases(lineCount, parsedTokens, objectCode);

        applyFlagsToObjectCode(lineCount, objectCode, instructionFormat, instructionFlags);
    }

    private static void processFormat2Instruction(String operand, String[] objectCode, int currentLine) {
        for (int regIndex = 0; regIndex < 9; regIndex++) {
            if (Character.toString(operand.charAt(0)).equals(converter.REG[regIndex][0])) {
                objectCode[currentLine] += converter.REG[regIndex][1];                        
                break;
            }
        }
        if (operand.length() > 1) { 
            for (int regIndex = 0; regIndex < 9; regIndex++) {
                if (Character.toString(operand.charAt(operand.length() - 1)).equals(converter.REG[regIndex][0])) {
                    objectCode[currentLine] += converter.REG[regIndex][1];
                    break;
                }
            }
        } else { 
            objectCode[currentLine] += "0";
        }
    }

    private static void processFormat3Instruction(int currentLine, int[][] flags, String[] references,
            String[][] symbolTable, int symbolCount, int[] addressCounter, String[][] parsedTokens,
            String baseAddress, String[] objectCode) {
        
        if (flags[currentLine][1] == 1 && flags[currentLine][0] == 0) {
            processFormat3ImmediateMode(currentLine, references, symbolTable, symbolCount, 
                addressCounter, parsedTokens, baseAddress, flags, objectCode);
        } else if (!parsedTokens[currentLine][2].equals(";")) {
            processFormat3StandardMode(currentLine, references, symbolTable, symbolCount, 
                addressCounter, parsedTokens, baseAddress, flags, objectCode);
        } 
        else {
            if (parsedTokens[currentLine][1].equals("RSUB")) {
                flags[currentLine][0] = 1;  // n flag
                flags[currentLine][1] = 1;  // i flag
            }
            objectCode[currentLine] += "000";
        }
    }

    private static void processFormat3ImmediateMode(int currentLine, String[] references,
            String[][] symbolTable, int symbolCount, int[] addressCounter, String[][] parsedTokens,
            String baseAddress, int[][] flags, String[] objectCode) {
        
        for (int symIndex = 0; symIndex < symbolCount; symIndex++) {
            if (references[currentLine].equalsIgnoreCase(symbolTable[symIndex][0])) {
                if (Integer.parseInt(symbolTable[symIndex][1], 16) - addressCounter[currentLine + 1] <= 2047 ) {
                    flags[currentLine][4] = 1;
                    objectCode[currentLine] += padHexString(
                        Integer.toHexString(
                            Integer.parseInt(symbolTable[symIndex][1], 16) - addressCounter[currentLine + 1]
                        ), 3
                    );
                } else {
                    processFormat3BaseRelative(currentLine, symIndex, symbolTable, parsedTokens, 
                        baseAddress, flags, objectCode);
                }
                break;
            } else if (isNumeric(parsedTokens[currentLine][2].substring(1))) {
                objectCode[currentLine] += padHexString(
                    Integer.toHexString(
                        Integer.parseInt(parsedTokens[currentLine][2].substring(1))
                    ), 3
                );
                break;
            }
        }
    }

    private static void processFormat3StandardMode(int currentLine, String[] references,
            String[][] symbolTable, int symbolCount, int[] addressCounter, String[][] parsedTokens,
            String baseAddress, int[][] flags, String[] objectCode) {
        
        int symIndex;
        for (symIndex = 0; symIndex < symbolCount; symIndex++) {
            if (references[currentLine].equalsIgnoreCase(symbolTable[symIndex][0])) {
                break;
            }
        }
        
        if (Integer.parseInt(symbolTable[symIndex][1], 16) - addressCounter[currentLine + 1] <= 2047 && Integer.parseInt(symbolTable[symIndex][1], 16) - addressCounter[currentLine + 1] > -2047) {
            flags[currentLine][4] = 1;
            objectCode[currentLine] += padHexString(
                Integer.toHexString(
                    Integer.parseInt(symbolTable[symIndex][1], 16) - addressCounter[currentLine + 1]
                ), 3
            );
        } else {
            processFormat3BaseRelative(currentLine, symIndex, symbolTable, parsedTokens, 
                baseAddress, flags, objectCode);
        }
    }

    private static void processFormat3BaseRelative(int currentLine, int symIndex, String[][] symbolTable,
            String[][] parsedTokens, String baseAddress,int[][] flags, String[] objectCode) {
        
        flags[currentLine][3] = 1;
        for (int baseIndex = 1; baseIndex < currentLine; baseIndex++) {
            if (parsedTokens[baseIndex][1].equalsIgnoreCase("base")) {
                baseAddress = parsedTokens[baseIndex][2];
            }
        }

        for (int baseSymIndex = 0; baseSymIndex < symbolTable.length; baseSymIndex++) {
            if (baseAddress.equalsIgnoreCase(symbolTable[baseSymIndex][0])) {
                objectCode[currentLine] += padHexString(
                    Integer.toHexString(
                        Integer.parseInt(symbolTable[symIndex][1], 16) - 
                        Integer.parseInt(symbolTable[baseSymIndex][1], 16)
                    ), 3
                );
                break;
            }
        }
    }

    private static void processFormat4Instruction(int currentLine, String[][] parsedTokens,
            String[] references, String[][] symbolTable, int symbolCount, String[] objectCode) {
        
        if (isNumeric(parsedTokens[currentLine][2].substring(1))) {
            objectCode[currentLine] += padHexString(
                Integer.toHexString(
                    Integer.parseInt(parsedTokens[currentLine][2].substring(1))
                ), 5
            );
            return;
        }
        
        for (int symIndex = 0; symIndex < symbolCount; symIndex++) {
            if (references[currentLine].equalsIgnoreCase(symbolTable[symIndex][0])) {
                objectCode[currentLine] += padHexString(symbolTable[symIndex][1], 5);
                break;
            }
        }
    }

    private static void processSpecialCases(int lineCount, String[][] parsedTokens, String[] objectCode) {
        for (int currentLine = 1; currentLine < lineCount - 1; currentLine++) {
            if (objectCode[currentLine] == null) {
                switch (parsedTokens[currentLine][1]) {
                    case "WORD":
                        objectCode[currentLine] = padHexString(
                            Integer.toHexString(
                                Integer.parseInt(parsedTokens[currentLine][2])
                            ), 6
                        );
                        break;
                    case "BYTE":
                        if (parsedTokens[currentLine][2].charAt(0) == 'C') {
                            objectCode[currentLine] = padHexString(
                                convertToASCII(
                                    parsedTokens[currentLine][2].substring(
                                        2, (parsedTokens[currentLine][2].length() - 1)
                                    )
                                ), 6
                            );
                        } else {
                            objectCode[currentLine] = padHexString(
                                parsedTokens[currentLine][2].substring(
                                    2, (parsedTokens[currentLine][2].length() - 1)
                                ), 6
                            );
                        }
                        break;
                }
            }
        }
    }

    private static void applyFlagsToObjectCode(int lineCount, String[] objectCode,
            int[] instructionFormat, int[][] flags) {
        
        for (int currentLine = 1; currentLine < lineCount - 1; currentLine++) {
            if (objectCode[currentLine] != null && 
                (instructionFormat[currentLine] == 3 || instructionFormat[currentLine] == 4)) {
                objectCode[currentLine] = applyInstructionFlags(
                    objectCode[currentLine],
                    flags[currentLine][0],
                    flags[currentLine][1],
                    flags[currentLine][2],
                    flags[currentLine][3],
                    flags[currentLine][4],
                    flags[currentLine][5]
                );
            }
        }
    }

    private static void printAssemblyListing(int lineCount, int[] addressCounter,
            String[][] parsedTokens, String[] objectCode, int[][] flags) {
        
        System.out.format("%-12s", "Location");
        System.out.format("%-12s", "Labels");
        System.out.format("%-14s", "Instruction");
        System.out.format("%-14s", "Reference");
        System.out.format("%-14s", "Obj. Code");
        System.out.print("N I X B P E\n\n");
        
        for (int currentLine = 0; currentLine < lineCount; currentLine++) {
            System.out.format("%-12s", padHexString(Integer.toHexString(addressCounter[currentLine]), 4).toUpperCase());
            System.out.format("%-12s", parsedTokens[currentLine][0]);
            System.out.format("%-14s", parsedTokens[currentLine][1]);
            System.out.format("%-14s", parsedTokens[currentLine][2]);
            
            if (objectCode[currentLine] == null) {
                System.out.format("%-14s", "No Obj. Code");
            } else {
                System.out.format("%-14s", objectCode[currentLine]);
                for (int flagIndex = 0; flagIndex < 6; flagIndex++) {
                    System.out.print(flags[currentLine][flagIndex] + " ");
                }
            }
            System.out.println("");
        }
    }

    private static void printSymbolTable(int symbolCount, String[][] symbolTable) {
    System.out.format("%-12s%-8s\n\n", "Symbol", "Location");
    for (int symIndex = 0; symIndex < symbolCount; symIndex++) {
        System.out.format("%-12s", symbolTable[symIndex][0]);
        System.out.format("%-8s\n", padHexString(symbolTable[symIndex][1], 4).toUpperCase());
    }
}

    private static void generateObjectProgram(int lineCount, String[][] parsedTokens,
            String programStart, String programLength, int[] addressCounter,
            String[] objectCode, int[] instructionFormat) {
        
        System.out.println("\n" + "H^" + parsedTokens[0][0] + "^" + 
            padHexString(programStart, 6) + "^" + padHexString(programLength, 6).toUpperCase());
        
        int currentLine = 1;
        String textRecord = "";
        
        while (currentLine < lineCount && !parsedTokens[currentLine][1].equalsIgnoreCase("End")) {
            int blockEnd = currentLine;
            boolean endBlock = false;
            
            while (blockEnd < (currentLine + 10) && blockEnd < lineCount && !endBlock) {
                if (parsedTokens[blockEnd][1].equals("RESB") || 
                    parsedTokens[blockEnd][1].equals("RESW") || 
                    parsedTokens[blockEnd][1].equalsIgnoreCase("End")) {
                    endBlock = true;
                } else {
                    if (objectCode[blockEnd] != null) {
                        textRecord += ("^" + objectCode[blockEnd]);
                    }
                    blockEnd++;
                }
            }
            
            // Output text record if it contains data
            if (textRecord.length() > 6 && blockEnd > currentLine) {
                System.out.println("T^" + 
                    padHexString(Integer.toHexString(addressCounter[currentLine]).toUpperCase(), 6) + "^" + 
                    padHexString(Integer.toHexString(addressCounter[blockEnd] - addressCounter[currentLine]), 2).toUpperCase() + 
                    textRecord);
            }
            
            // Move to next block
            currentLine = endBlock ? blockEnd + 1 : blockEnd;
            textRecord = "";
        }

        for (currentLine = 1; currentLine < lineCount - 1; currentLine++) {
            if (instructionFormat[currentLine] == 4) {
                System.out.println("M^" + 
                    padHexString(Integer.toHexString(addressCounter[currentLine] + 1).toUpperCase(), 4) + "^05");
            }
        }

        System.out.println("E^" + padHexString(programStart, 6));
    }

    private static boolean isNumeric(String input) {
        if (input == null) {
            return false;
        }
        try {
            Integer.parseInt(input);
            return true;
        } catch (NumberFormatException nfe) {
            return false;
        }
    }

    private static String convertToASCII(String input) { //revise
        StringBuilder hexString = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            hexString.append(Integer.toHexString((int) input.charAt(i)));
        }
        return hexString.toString();
    }

    private static String padHexString(String hexString, int desiredLength) {
        if (desiredLength == 8) { 
        desiredLength = 4;
    }
        if (desiredLength > hexString.length()) {
            return "0".repeat(desiredLength - hexString.length()) + hexString;
        } else {
            return hexString.substring(hexString.length() - desiredLength);
        }
    }

    private static String applyInstructionFlags(String objectCode, int n, int i, int x, int b, int p, int e) { //revise
        int opcodeModifier = (n == 1 && i == 1) ? 3 : (n == 1 ? 2 : 1);
        
        String flagBits = Integer.toString(x) + 
                         Integer.toString(b) + 
                         Integer.toString(p) + 
                         Integer.toString(e);
        
        String flagsHex = Integer.toHexString(Integer.parseInt(flagBits, 2));
        
        StringBuilder modifiedCode = new StringBuilder();
        for (int pos = 0; pos < objectCode.length(); pos++) {
            if (pos == 1) {
                String currentDigit = Character.toString(objectCode.charAt(pos));
                modifiedCode.append(Integer.toHexString(Integer.parseInt(currentDigit, 16) + opcodeModifier));
            } else {
                modifiedCode.append(objectCode.charAt(pos));
            }
        }
        
        return modifiedCode.insert(2, flagsHex).toString().toUpperCase();
    }
}