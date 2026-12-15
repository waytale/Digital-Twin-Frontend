import sys
import types
import unittest
from pathlib import Path

SCRIPT_DIRECTORY = Path(__file__).parents[3] / "src" / "main" / "resources" / "scripts"
sys.path.insert(0, str(SCRIPT_DIRECTORY))

sys.modules.setdefault("numpy", types.ModuleType("numpy"))
sys.modules.setdefault("pandas", types.ModuleType("pandas"))
sklearn = sys.modules.setdefault("sklearn", types.ModuleType("sklearn"))
linear_regression = types.ModuleType("sklearn.linear_model")
linear_regression.LinearRegression = type("LinearRegression", (), {})
sklearn.linear_model = linear_regression
sys.modules.setdefault("sklearn.linear_model", linear_regression)

from prediction_new import organize_data_by_vm


class OrganizeDataByVmTest(unittest.TestCase):
    def test_preserves_vm_names_and_orders_samples_chronologically(self):
        rows = [
            ("2025-01-01T00:01:00", 30.0, "api-server"),
            ("2025-01-01T00:01:00", 40.0, "worker"),
            ("2025-01-01T00:00:00", 10.0, "api-server"),
            ("2025-01-01T00:00:00", 20.0, "worker"),
        ]

        result = organize_data_by_vm(rows, based_on=2, vm_count=2)

        self.assertEqual(
            {
                "api-server": [
                    ("2025-01-01T00:00:00", 10.0),
                    ("2025-01-01T00:01:00", 30.0),
                ],
                "worker": [
                    ("2025-01-01T00:00:00", 20.0),
                    ("2025-01-01T00:01:00", 40.0),
                ],
            },
            result,
        )


if __name__ == "__main__":
    unittest.main()
