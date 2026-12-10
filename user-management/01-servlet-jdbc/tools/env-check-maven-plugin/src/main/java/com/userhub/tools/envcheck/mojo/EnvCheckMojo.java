package com.userhub.tools.envcheck.mojo;

import com.userhub.tools.envcheck.check.RequiredKeysCheck;
import com.userhub.tools.envcheck.env.DotEnvReader;
import com.userhub.tools.envcheck.env.KeyLookup;
import com.userhub.tools.envcheck.profile.ActiveProfile;
import com.userhub.tools.envcheck.rule.ProfileRule;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Mojo(name = "check", defaultPhase = LifecyclePhase.VALIDATE, threadSafe = true)
public class EnvCheckMojo extends AbstractMojo {

    @Parameter(property = "env-check.envFile", defaultValue = "${project.basedir}/.env")
    private File envFile;

    @Parameter(property = "env-check.profile")
    private String profile;

    @Parameter
    private List<ProfileRule> rules = new ArrayList<>();

    @Parameter(property = "env-check.skip", defaultValue = "false")
    private boolean skip;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("env-check skipped");
            return;
        }
        KeyLookup lookup = new KeyLookup(System.getenv(), readDotEnv());
        String activeProfile = ActiveProfile.resolve(profile, lookup);
        List<String> required = RequiredKeysCheck.requiredKeys(rules, activeProfile, lookup);

        if (required.isEmpty()) {
            getLog().info("env-check: profile '" + activeProfile + "' has no required keys");
            return;
        }
        List<String> missing = RequiredKeysCheck.missingKeys(required, lookup);
        if (!missing.isEmpty()) {
            throw new MojoFailureException(failureMessage(activeProfile, missing));
        }
        getLog().info("env-check: profile '" + activeProfile + "': all " + required.size()
                + " required keys are set " + required);
    }

    private Map<String, String> readDotEnv() throws MojoExecutionException {
        try {
            return DotEnvReader.read(envFile.toPath());
        } catch (IOException e) {
            throw new MojoExecutionException("Cannot read " + envFile, e);
        }
    }

    private String failureMessage(String activeProfile, List<String> missing) {
        return "Profile '" + activeProfile + "' needs these keys, but they have no value: " + missing + System.lineSeparator()
                + "Set them as environment variables or in " + envFile
                + " (or skip once with -Denv-check.skip=true).";
    }
}
