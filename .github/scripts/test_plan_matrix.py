"""python .github/scripts/test_plan_matrix.py"""
import unittest

from plan_matrix import affected, builds, released, version_of


class PlanTest(unittest.TestCase):
    def test_all_fifteen(self):
        self.assertEqual(15, len(builds()))

    def test_docs_build_nothing(self):
        self.assertEqual([], affected(["README.md", "docs/USING.md", "branding/LISTING.md", ".github/workflows/build.yml",
                                       "gui/src/dev/java/X.java", "scripts/client_tour.py"]))

    def test_one_loader_folder(self):
        self.assertEqual(["fabric-26.2"], affected(["fabric-26.2/build.gradle"]))

    def test_shared_folders(self):
        self.assertEqual(15, len(affected(["common/src/main/java/X.java"])))
        self.assertEqual(9, len(affected(["version-26/src/main/java/X.java"])))
        self.assertEqual(3, len(affected(["version-1.20.1/src/main/java/X.java"])))
        self.assertEqual(5, len(affected(["gui/src/emi/java/X.java"])))
        self.assertEqual(6, len(affected(["gui/src/reiforge/java/X.java"])))

    def test_release_takes_matching_versions(self):
        version = version_of("forge-26.3")
        self.assertIn("forge-26.3", released("v" + version))
        self.assertEqual([], released("v1999.1.1"))


if __name__ == "__main__":
    unittest.main()
