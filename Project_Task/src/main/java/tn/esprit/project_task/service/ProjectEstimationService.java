package tn.esprit.project_task.service;
import org.springframework.stereotype.Service;
import tn.esprit.project_task.dto.EstimateResult;
import tn.esprit.project_task.entity.ProjectCategory;
import tn.esprit.project_task.dto.ProjectEstimationRequest;

import java.time.temporal.ChronoUnit;
import java.util.Map;

@Service
public class ProjectEstimationService {

        private static final Map<ProjectCategory, Double> CATEGORY_COMPLEXITY = Map.of(
                ProjectCategory.DESIGN, 1.2,
                ProjectCategory.SOFTWARE_DEVELOPMENT, 1.8,  // Increased for software
                ProjectCategory.MARKETING, 1.0,
                ProjectCategory.FINANCE, 1.0,
                ProjectCategory.RESEARCH, 2.0,  // Research can be highly unpredictable
                ProjectCategory.EDUCATION, 1.5,
                ProjectCategory.CONSTRUCTION, 2.2,  // Construction often has delays
                ProjectCategory.HEALTHCARE, 1.6,
                ProjectCategory.OTHER, 1.7
        );

        private static final double BASE_HOURS_PER_WORD = 0.3;  // Reduced from 0.5
        private static final double MINIMUM_PROJECT_HOURS = 16; // At least 2 days

        public EstimateResult estimateProject(ProjectEstimationRequest request) {
            // Calculate base hours with more sophisticated approach
            double baseHours = calculateBaseHours(request.getDescription());

            // Apply category complexity factor
            double complexityFactor = CATEGORY_COMPLEXITY.getOrDefault(request.getCategory(), 1.0);
            double adjustedHours = baseHours * complexityFactor;

            // Adjust for timeline with non-linear scaling
            long daysBetween = ChronoUnit.DAYS.between(
                    request.getStartDate().toInstant(),
                    request.getEndDate().toInstant()
            );

            double timelineFactor = calculateTimelineFactor(daysBetween);
            double finalHours = adjustedHours * timelineFactor;

            // Non-linear scaling for very large projects
            finalHours = applyLongTermAdjustment(finalHours, daysBetween);

            // Determine complexity with adjusted thresholds
            String complexity = determineComplexity(finalHours, daysBetween);

            // Suggest team size with realistic constraints
            int suggestedTeamSize = calculateTeamSize(finalHours, daysBetween, complexity);

            // Risk assessment with more factors
            String riskAssessment = assessRisk(finalHours, daysBetween, suggestedTeamSize);

            return new EstimateResult(
                    Math.round(finalHours * 10) / 10.0,
                    complexity,
                    suggestedTeamSize,
                    riskAssessment
            );
        }

        private double calculateBaseHours(String description) {
            // More sophisticated base calculation
            int wordCount = description.split("\\s+").length;
            double baseEstimate = wordCount * BASE_HOURS_PER_WORD;

            // Consider sentence count and paragraph count as additional factors
            int sentenceCount = description.split("[.!?]+").length;
            int paragraphCount = description.split("\n\n").length;

            // Add factors for structure
            baseEstimate += sentenceCount * 0.5;
            baseEstimate += paragraphCount * 2;

            return Math.max(MINIMUM_PROJECT_HOURS, baseEstimate);
        }

        private double calculateTimelineFactor(long days) {
            // More granular timeline factors with non-linear progression
            if (days < 3) return 2.0;   // Extreme rush
            if (days < 7) return 1.5;   // Rush project
            if (days < 14) return 1.2;  // Tight timeline
            if (days < 30) return 1.0;  // Normal
            if (days < 90) return 0.9;  // Comfortable
            if (days < 180) return 0.85; // Longer projects get efficiency gains
            return 0.8;                // Very long projects
        }

        private double applyLongTermAdjustment(double hours, long days) {
            // Apply non-linear adjustments for very long projects
            if (days > 180) {  // 6+ months
                // Long projects have additional overhead (management, coordination)
                return hours * 1.2;
            }
            if (days > 365) {  // 1+ year
                // Very long projects have even more overhead
                return hours * 1.5;
            }
            return hours;
        }

        private String determineComplexity(double hours, long days) {
            // Complexity based on both size and duration
            double dailyIntensity = hours / days;

            if (hours < 40 && dailyIntensity < 0.5) return "Simple";
            if (hours < 100 && dailyIntensity < 1.0) return "Medium";
            if (hours < 500) return "Complex";
            return "Large-scale";  // New category for very big projects
        }

        private int calculateTeamSize(double hours, long days, String complexity) {
            double personDays = hours / 8;
            double dailyCapacity = personDays / days;

            // Base team size
            int baseTeamSize = (int) Math.ceil(dailyCapacity);

            // Adjust for complexity
            switch (complexity) {
                case "Large-scale":
                    // Large projects need more management overhead
                    return Math.max(5, baseTeamSize + 2);
                case "Complex":
                    return Math.max(3, baseTeamSize + 1);
                default:
                    return Math.max(1, baseTeamSize);
            }
        }

        private String assessRisk(double hours, long days, int teamSize) {
            double dailyLoad = hours / (days * 8);
            double perPersonLoad = dailyLoad / teamSize;

            if (perPersonLoad > 1.5 || teamSize > 10)
                return "High - Significant risk of delays and budget overruns";
            if (perPersonLoad > 1.0 || teamSize > 5)
                return "Medium - Requires careful management";
            if (days > 365)
                return "Medium - Long duration increases uncertainty";
            return "Low - Manageable workload";
        }
    }