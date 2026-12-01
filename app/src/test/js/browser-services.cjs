const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

const js = path.join(__dirname, "..", "..", "main", "resources", "static", "js");
const read = file => fs.readFileSync(path.join(js, file), "utf8");

async function main() {
  const fields = Object.fromEntries(
    ["savePrescription", "patientName", "medicines", "dosage", "notes", "heading"]
      .map(id => [id, { value: "", style: {}, addEventListener() {} }])
  );
  let onReady;
  const store = new Map([["token", "token"]]);
  const context = vm.createContext({
    URLSearchParams,
    console: { error() {}, warn() {} },
    window: { location: { origin: "https://clinic.example", search: "?mode=view&appointmentId=3" } },
    localStorage: { getItem: key => store.get(key), setItem: (key, value) => store.set(key, value) },
    document: {
      getElementById: id => fields[id],
      addEventListener: (event, handler) => { if (event === "DOMContentLoaded") onReady = handler; }
    },
    alert: message => { throw new Error(message); },
    fetch: async url => {
      assert.equal(url, "https://clinic.example/prescription/3/token");
      return { ok: true, json: async () => ({ prescription: {
        patientName: "Patient", medication: "Medicine", dosage: "Daily", doctorNotes: "Note"
      } }) };
    }
  });
  const config = new vm.SourceTextModule(read(path.join("config", "config.js")), { context });
  const prescriptions = new vm.SourceTextModule(read(path.join("services", "prescriptionServices.js")), { context });
  await prescriptions.link(() => config);
  await prescriptions.evaluate();
  const page = new vm.SourceTextModule(read("addPrescription.js"), { context });
  await page.link(() => prescriptions);
  await page.evaluate();
  await onReady();
  assert.equal(fields.patientName.value, "Patient");
  assert.equal(fields.medicines.value, "Medicine");
  assert.equal(fields.dosage.value, "Daily");
  assert.equal(fields.notes.value, "Note");
  assert.equal(fields.savePrescription.style.display, "none");

  context.fetch = async () => { throw new Error("offline"); };
  const failure = await prescriptions.namespace.savePrescription({}, "token");
  assert.equal(failure.success, false);
  assert.match(failure.message, /Unable to save/);

  context.setRole = role => store.set("userRole", role);
  vm.runInContext(read("render.js"), context);
  context.selectRole("loggedPatient");
  assert.equal(store.get("userRole"), "loggedPatient");
  assert.equal(context.window.location.href, "/pages/loggedPatientDashboard.html");
  console.log("Browser service tests passed");
}

main().catch(error => {
  console.error(error);
  process.exitCode = 1;
});
