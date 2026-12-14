const { spawn } = require("node:child_process");
const fs = require("node:fs");
const path = require("node:path");

const tomcatHome = process.env.CATALINA_HOME;

if (!tomcatHome) {
  console.error("Set CATALINA_HOME to your Apache Tomcat 10.1 installation directory.");
  process.exit(1);
}

const catalina = path.join(
  tomcatHome,
  "bin",
  process.platform === "win32" ? "catalina.bat" : "catalina.sh"
);

if (!fs.existsSync(catalina)) {
  console.error(`Tomcat startup script not found: ${catalina}`);
  process.exit(1);
}

function run(command, args) {
  return new Promise((resolve, reject) => {
    const child = spawn(command, args, {
      stdio: "inherit",
      shell: process.platform === "win32",
    });

    child.once("error", reject);
    child.once("close", (code, signal) => {
      if (code === 0) {
        resolve();
      } else {
        reject(new Error(`${command} exited with ${signal || `code ${code}`}`));
      }
    });
  });
}

async function main() {
  await run("mvn", ["clean", "package"]);

  const war = path.join(__dirname, "..", "target", "video-game-library-tracker.war");
  if (!fs.existsSync(war)) {
    throw new Error(`Build succeeded but the WAR was not found: ${war}`);
  }

  const webapps = path.join(tomcatHome, "webapps");
  if (!fs.existsSync(webapps)) {
    throw new Error(`Tomcat webapps directory not found: ${webapps}`);
  }

  fs.copyFileSync(war, path.join(webapps, path.basename(war)));
  await run(catalina, ["run"]);
}

main().catch((error) => {
  console.error(error.message);
  process.exitCode = 1;
});
