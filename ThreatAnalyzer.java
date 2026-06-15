import java.util.*;
import java.io.*;
import java.net.*;

public class ThreatAnalyzer {

    private final String inputURL;
    private final ArrayList<String> suspiciousWords = new ArrayList<>();
    private final ArrayList<String> trustedDomains = new ArrayList<>();
    private final ArrayList<String> fakePatterns = new ArrayList<>();
    private final HashMap<String, Integer> findings = new HashMap<>();
    private int riskScore = 0;

    public ThreatAnalyzer(String inputURL) {
        this.inputURL = inputURL.toLowerCase();
    }

    private void loadFile(String fileName, ArrayList<String> list) {
        try {
            Scanner fileReader = new Scanner(new File(fileName));
            while(fileReader.hasNextLine()) {
                String line = fileReader.nextLine().trim().toLowerCase();
                if(!line.isEmpty()) {
                    list.add(line);
                }
            }
            fileReader.close();
        }
        catch(Exception e) {
            System.out.println("Missing file: " + fileName);
        }
    }

    public void loadThreatIntel() {
        loadFile("suspicious_words.txt", suspiciousWords);
        loadFile("trusted_domains.txt", trustedDomains);
        loadFile("fake_brand_patterns.txt", fakePatterns);
    }

    private String getHost() {
        try {
            String temp = inputURL;
            if(!temp.startsWith("http")) {
                temp = "https://" + temp;
            }
            URI uri = new URI(temp);
            String host = uri.getHost();
            if(host != null) {
                return host.toLowerCase();
            }
        }
        catch(Exception e) {
        }
        return "";
    }

    private boolean isTrustedDomain() {
        String host = getHost();
        for(String trusted : trustedDomains) {
            if(host.equals(trusted)) {
                return true;
            }
        }
        return false;
    }

    private void addRisk(String reason, int weight) {
        riskScore += weight;
        findings.put(reason, weight);
        System.out.println("Warning: " + reason + " (+" + weight + ")");
    }

    private void analyzeProtocol() {
        if(inputURL.startsWith("http://")) {
            addRisk("Unsafe HTTP protocol", 2);
        }
    }

    private void analyzeKeywords() {
        for(String word : suspiciousWords) {
            if(inputURL.contains(word)) {
                addRisk("Keyword -> " + word, 1);
            }
        }
    }

    private void analyzeFakeBrands() {
        for(String pattern : fakePatterns) {
            if(inputURL.contains(pattern)) {
                addRisk("Brand impersonation", 3);
            }
        }
    }

    private void analyzeTypos() {
        String[] typoPatterns = {"amaz0n", "paypa1", "g00gle", "micr0soft", "app1e", "faceb00k"};
        for(String typo : typoPatterns) {
            if(inputURL.contains(typo)) {
                addRisk("Typosquatting -> " + typo, 4);
            }
        }
    }

    private void analyzeNumbers() {
        int count = 0;
        for(char ch : inputURL.toCharArray()) {
            if(Character.isDigit(ch)) count++;
        }
        if(count >= 3) {
            addRisk("Too many numbers", 2);
        }
    }

    private void analyzeSpecialChars() {
        if(inputURL.contains("@")) {
            addRisk("@ redirection trick", 4);
        }
    }

    private void analyzeSubdomains() {
        String host = getHost();
        int dots = 0;
        for(char ch : host.toCharArray()) {
            if(ch == '.') dots++;
        }
        if(dots >= 3) {
            addRisk("Suspicious subdomain structure", 3);
        }
    }

    public void startAnalysis() {
        System.out.println("\n===== ANALYZING =====");
        
        if(isTrustedDomain()) {
            System.out.println("Trusted official domain");
            System.out.println("\nSAFE LINK");
            return;
        }
        
        analyzeProtocol();
        analyzeKeywords();
        analyzeFakeBrands();
        analyzeTypos();
        analyzeNumbers();
        analyzeSpecialChars();
        analyzeSubdomains();
        showFinalDecision();
    }

    private void showFinalDecision() {
        System.out.println("\n===== FINAL RESULT =====");
        
        if(riskScore == 0) {
            System.out.println("SAFE LINK");
        }
        else if(riskScore <= 2) {
            System.out.println("OBSERVE: One weak indicator found. Not enough evidence.");
        }
        else if(riskScore <= 5) {
            System.out.println("SUSPICIOUS LINK: Multiple phishing indicators detected.");
        }
        else {
            System.out.println("HIGH RISK PHISHING LINK");
        }
        System.out.println("Risk Score: " + riskScore);
    }
}